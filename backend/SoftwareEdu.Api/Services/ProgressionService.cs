using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using Microsoft.EntityFrameworkCore;
using SoftwareEdu.Api.Config;
using SoftwareEdu.Api.Data;
using SoftwareEdu.Api.Domain;
using SoftwareEdu.Api.Dtos;

namespace SoftwareEdu.Api.Services;

public sealed class ProgressionService(ProgressionDbContext db, ProgressionConfigCatalog catalog, AnalyticsOutboxService analytics)
{
    public LearningPathsResponseDto GetLearningPaths()
    {
        var paths = catalog.Current.Paths.Paths
            .Where(x => x.Status == "active")
            .Select(x => new LearningPathSummaryDto(
                x.Id, x.Slug, x.Title, x.Subtitle, x.Outcome, x.Difficulty, x.EstimatedWeeks,
                catalog.Current.Paths.ContentVersion,
                x.Ranks.OrderBy(r => r.Order).Select(r => new RankPreviewDto(r.Id, r.Label, r.Goal, r.Order)).ToList(),
                x.Id == "fullstack-dotnet-angular"))
            .ToList();
        return new LearningPathsResponseDto(paths);
    }

    public async Task<SelectPathResponseDto> SelectPathAsync(string learnerId, SelectPathRequestDto request)
    {
        ValidateClientRequestId(request.ClientRequestId);
        var payloadHash = Hash(request);
        var idempotency = await GetOrCreateIdempotencyAsync(learnerId, request.ClientRequestId, "select_path", payloadHash);
        if (idempotency.ResponseJson is not null)
        {
            var replay = JsonSerializer.Deserialize<SelectPathResponseDto>(idempotency.ResponseJson, JsonOptions)!;
            return replay with { Idempotency = replay.Idempotency with { Replay = true, Behavior = "idempotent_replay" }, EmittedEvents = [] };
        }

        var path = catalog.Current.Paths.Paths.SingleOrDefault(x => x.Id == request.PathId && x.Status == "active")
            ?? throw new ApiException(404, "PATH_NOT_FOUND", "Learning path was not found or is inactive.");
        var firstRank = path.Ranks.OrderBy(x => x.Order).First();
        var firstModule = firstRank.Modules.OrderBy(x => x.Order).FirstOrDefault();
        var profile = await db.LearnerProfiles.SingleAsync(x => x.LearnerId == learnerId);
        profile.ActivePathId = path.Id;
        profile.CurrentRankId = firstRank.Id;
        profile.CurrentModuleId = firstModule?.Id;
        profile.UpdatedAt = DateTimeOffset.UtcNow;

        var events = new List<AnalyticsEventReceiptDto>
        {
            analytics.Add(learnerId, "select_learning_path", new { learning_path_id = path.Id, client_request_id = request.ClientRequestId, progression_rule_version = catalog.Current.Manifest.RuleSetVersion, is_internal = true, user_tier = "internal_test" })
        };

        foreach (var template in catalog.Current.Missions.Missions.Where(x => x.PathId == path.Id && x.AssignOnPathStart))
        {
            if (!await db.LearnerMissions.AnyAsync(x => x.LearnerId == learnerId && x.MissionTemplateId == template.Id))
            {
                var mission = new LearnerMission { Id = $"mission-{Guid.NewGuid():N}", LearnerId = learnerId, MissionTemplateId = template.Id };
                db.LearnerMissions.Add(mission);
                events.Add(analytics.Add(learnerId, "assign_mission", new { mission_id = mission.Id, mission_template_id = template.Id, learning_path_id = path.Id, progression_rule_version = catalog.Current.Manifest.RuleSetVersion, is_internal = true }));
            }
        }

        await db.SaveChangesAsync();
        var assigned = await ActiveMissionDtosAsync(learnerId);
        var response = new SelectPathResponseDto(new IdempotencyDto(request.ClientRequestId, false, "new_action"), await ProfileDtoAsync(learnerId), assigned, events);
        idempotency.ResponseJson = JsonSerializer.Serialize(response, JsonOptions);
        await db.SaveChangesAsync();
        return response;
    }

    public async Task<DashboardResponseDto> GetDashboardAsync(string learnerId) => new(await ProfileDtoAsync(learnerId), await ActiveMissionDtosAsync(learnerId), []);
    public async Task<MissionDetailDto> GetMissionDetailAsync(string learnerId, string missionId)
    {
        var mission = await db.LearnerMissions.SingleOrDefaultAsync(x => x.LearnerId == learnerId && x.Id == missionId)
            ?? throw new ApiException(404, "MISSION_NOT_FOUND", "Mission was not found for this learner.");
        return MissionDetailDto(mission);
    }

    public async Task<StartMissionResponseDto> StartMissionAsync(string learnerId, string missionId, StartMissionRequestDto request)
    {
        ValidateClientRequestId(request.ClientRequestId);
        var payloadHash = Hash(request);
        var idem = await GetOrCreateIdempotencyAsync(learnerId, request.ClientRequestId, $"start_mission:{missionId}", payloadHash);
        if (idem.ResponseJson is not null)
        {
            var replay = JsonSerializer.Deserialize<StartMissionResponseDto>(idem.ResponseJson, JsonOptions)!;
            return replay with { Idempotency = replay.Idempotency with { Replay = true, Behavior = "idempotent_replay" }, EmittedEvents = [] };
        }
        var mission = await db.LearnerMissions.SingleOrDefaultAsync(x => x.LearnerId == learnerId && x.Id == missionId) ?? throw new ApiException(404, "MISSION_NOT_FOUND", "Mission was not found for this learner.");
        if (mission.Status == MissionStatuses.Completed) throw new ApiException(409, "MISSION_ALREADY_COMPLETED", "Mission is already completed.");
        var events = new List<AnalyticsEventReceiptDto>();
        var idempotencyBehavior = "already_started_noop";
        if (mission.Status == MissionStatuses.Assigned)
        {
            mission.Status = MissionStatuses.Started;
            mission.StartedAt = DateTimeOffset.UtcNow;
            mission.StartClientRequestId = request.ClientRequestId;
            events.Add(analytics.Add(learnerId, "start_mission", new { mission_id = mission.Id, mission_template_id = mission.MissionTemplateId, client_request_id = request.ClientRequestId, is_internal = true }));
            idempotencyBehavior = "new_action";
        }
        await db.SaveChangesAsync();
        var response = new StartMissionResponseDto(new IdempotencyDto(request.ClientRequestId, false, idempotencyBehavior), MissionDetailDto(mission), events);
        idem.ResponseJson = JsonSerializer.Serialize(response, JsonOptions);
        await db.SaveChangesAsync();
        return response;
    }

    public async Task<CompleteMissionResponseDto> CompleteMissionAsync(string learnerId, string missionId, CompleteMissionRequestDto request)
    {
        ValidateClientRequestId(request.ClientRequestId);
        if (request.TimeSpentSeconds is < 0 or > 86_400)
            throw new ApiException(400, "VALIDATION_ERROR", "timeSpentSeconds must be between 0 and 86400 when provided.");

        var payloadHash = Hash(request);
        await using var transaction = await db.Database.BeginTransactionAsync();
        try
        {
            var idem = await GetOrCreateIdempotencyAsync(learnerId, request.ClientRequestId, $"complete_mission:{missionId}", payloadHash);
            if (idem.ResponseJson is not null)
            {
                var replay = JsonSerializer.Deserialize<CompleteMissionResponseDto>(idem.ResponseJson, JsonOptions)!;
                return replay with { Idempotency = replay.Idempotency with { Replay = true, Behavior = "idempotent_replay" }, EmittedEvents = [] };
            }
            var mission = await db.LearnerMissions.SingleOrDefaultAsync(x => x.LearnerId == learnerId && x.Id == missionId) ?? throw new ApiException(404, "MISSION_NOT_FOUND", "Mission was not found for this learner.");
            var template = MissionTemplate(mission.MissionTemplateId);
            ValidateCompletionVerification(template, request);
            if (mission.Status == MissionStatuses.Completed) throw new ApiException(409, "MISSION_ALREADY_COMPLETED", "Mission is already completed.");
            if (await db.XpTransactions.AnyAsync(x => x.LearnerId == learnerId && x.SourceType == "mission" && x.SourceId == mission.Id && x.Reason == "mission_completion"))
                throw new ApiException(409, "MISSION_ALREADY_COMPLETED", "Mission completion reward was already applied.");

            var before = await SnapshotAsync(learnerId);
            var reward = Reward(template.RewardId);
            var xp = Math.Min(reward.Amount ?? 0, catalog.Current.XpRules.CompletionXpCapPerMission);
            var profile = await db.LearnerProfiles.SingleAsync(x => x.LearnerId == learnerId);
            mission.Status = MissionStatuses.Completed;
            mission.CompletedAt = DateTimeOffset.UtcNow;
            mission.CompleteClientRequestId = request.ClientRequestId;
            profile.TotalXp += xp;
            ApplyLevel(profile);
            profile.CurrentStreakDays = profile.LastMeaningfulActionDate == DateOnly.FromDateTime(DateTime.UtcNow) ? profile.CurrentStreakDays : profile.CurrentStreakDays + 1;
            profile.LastMeaningfulActionDate = DateOnly.FromDateTime(DateTime.UtcNow);
            profile.UpdatedAt = DateTimeOffset.UtcNow;
            db.XpTransactions.Add(new XpTransaction { Id = $"xp-{Guid.NewGuid():N}", LearnerId = learnerId, SourceId = mission.Id, Amount = xp, IdempotencyKey = request.ClientRequestId, RuleVersion = catalog.Current.Manifest.RuleSetVersion });
            var learnerReward = new LearnerReward { Id = $"reward-{Guid.NewGuid():N}", LearnerId = learnerId, RewardId = reward.Id, SourceId = mission.Id, RuleVersion = catalog.Current.Manifest.RuleSetVersion };
            db.LearnerRewards.Add(learnerReward);
            List<SkillProgressDto> unlocked = [];
            if (reward.SkillId is not null)
            {
                var skillConfig = catalog.Current.Skills.Skills.Single(x => x.Id == reward.SkillId);
                var skill = await db.SkillProgress.FindAsync(learnerId, reward.SkillId);
                if (skill is null)
                {
                    skill = new SkillProgress { LearnerId = learnerId, SkillId = reward.SkillId, Level = 1, Status = "unlocked", ProgressPoints = skillConfig.UnlockPoints };
                    db.SkillProgress.Add(skill);
                    unlocked.Add(SkillDto(skill));
                }
            }
            var after = await SnapshotAsync(learnerId);
            var events = new List<AnalyticsEventReceiptDto>
            {
                analytics.Add(learnerId, "complete_mission", new { mission_id = mission.Id, mission_template_id = mission.MissionTemplateId, verification_method = template.Verification.Method, verification_check_id = request.VerificationPayload?.CheckId, time_spent_seconds = request.TimeSpentSeconds, verified = true, client_request_id = request.ClientRequestId, is_internal = true }),
                analytics.Add(learnerId, "earn_xp", new { mission_id = mission.Id, xp_amount = xp, xp_reason = "mission_completion", progression_rule_version = catalog.Current.Manifest.RuleSetVersion, client_request_id = request.ClientRequestId, is_internal = true }),
                analytics.Add(learnerId, "continue_streak", new { streak_days_after = profile.CurrentStreakDays, client_request_id = request.ClientRequestId, is_internal = true })
            };
            if (after.Level != before.Level) events.Add(analytics.Add(learnerId, "change_level", new { level_before = before.Level, level_after = after.Level, client_request_id = request.ClientRequestId, is_internal = true }));
            foreach (var skill in unlocked) events.Add(analytics.Add(learnerId, "unlock_skill", new { skill_id = skill.SkillId, client_request_id = request.ClientRequestId, is_internal = true }));
            await db.SaveChangesAsync();

            var granted = new RewardGrantedDto(reward.Id, reward.Type, reward.Label, reward.Amount, reward.SkillId, null, null, learnerReward.Id, learnerReward.AwardedAt, "mission", mission.Id, catalog.Current.Manifest.RuleSetVersion);
            var response = new CompleteMissionResponseDto(new IdempotencyDto(request.ClientRequestId, false, "new_action"), MissionDetailDto(mission), before, await SnapshotAsync(learnerId), xp, [granted], unlocked, [], null, after.Level != before.Level ? new { fromLevel = before.Level, toLevel = after.Level } : null, new { before = before.CurrentStreakDays, after = profile.CurrentStreakDays, graceUsed = false }, await ActiveMissionDtosAsync(learnerId), new NextActionDto("start_mission", "Continue your learning path", "/dashboard"), events);
            mission.CompletionResponseJson = JsonSerializer.Serialize(response, JsonOptions);
            idem.ResponseJson = mission.CompletionResponseJson;
            await db.SaveChangesAsync();
            await transaction.CommitAsync();
            return response;
        }
        catch (DbUpdateException ex) when (IsUniqueConstraintViolation(ex))
        {
            throw new ApiException(409, "MISSION_ALREADY_COMPLETED", "Mission completion was already applied.");
        }
    }

    private async Task<IdempotencyRecord> GetOrCreateIdempotencyAsync(string learnerId, string clientRequestId, string action, string payloadHash)
    {
        var existing = await db.IdempotencyRecords.FindAsync(learnerId, clientRequestId);
        if (existing is not null)
        {
            if (existing.ActionName != action || existing.PayloadHash != payloadHash) throw new ApiException(409, "IDEMPOTENCY_CONFLICT", "clientRequestId was reused for a different action or payload.");
            return existing;
        }
        var record = new IdempotencyRecord { LearnerId = learnerId, ClientRequestId = clientRequestId, ActionName = action, PayloadHash = payloadHash };
        db.IdempotencyRecords.Add(record);
        return record;
    }

    private async Task<LearnerProfileDto> ProfileDtoAsync(string learnerId)
    {
        var learner = await db.Learners.SingleAsync(x => x.Id == learnerId);
        var profile = await db.LearnerProfiles.SingleAsync(x => x.LearnerId == learnerId);
        var path = profile.ActivePathId is null ? null : catalog.Current.Paths.Paths.Single(x => x.Id == profile.ActivePathId);
        var rank = CurrentRank(profile);
        var skills = (await db.SkillProgress.Where(x => x.LearnerId == learnerId).ToListAsync())
            .Select(SkillDto)
            .ToList();
        var recentRewards = (await db.LearnerRewards.Where(x => x.LearnerId == learnerId).ToListAsync())
            .OrderByDescending(x => x.AwardedAt)
            .Take(5)
            .ToList();
        return new LearnerProfileDto(learner.Id, learner.DisplayName, learner.UserTier, learner.IsInternal,
            path is null ? null : new ActivePathDto(path.Id, path.Slug, path.Title, profile.CurrentRankId!, profile.CurrentModuleId, catalog.Current.Manifest.ContentVersion),
            profile.Level, profile.CurrentXp, profile.XpToNextLevel, profile.TotalXp,
            new RankDto(rank.Id, rank.Label, rank.Order, Math.Min(100, profile.CurrentXp * 100 / Math.Max(1, profile.CurrentXp + profile.XpToNextLevel))),
            new StreakDto(profile.CurrentStreakDays, profile.LastMeaningfulActionDate?.ToString("yyyy-MM-dd"), true, false), skills, [], recentRewards.Select(RewardGrantedDto).ToList(), null);
    }

    private async Task<List<MissionSummaryDto>> ActiveMissionDtosAsync(string learnerId)
    {
        var missions = (await db.LearnerMissions.Where(x => x.LearnerId == learnerId && x.Status != MissionStatuses.Completed).ToListAsync())
            .OrderBy(x => x.AssignedAt)
            .ToList();
        return missions.Select(MissionSummaryDto).ToList();
    }

    private MissionSummaryDto MissionSummaryDto(LearnerMission mission)
    {
        var t = MissionTemplate(mission.MissionTemplateId);
        return new MissionSummaryDto(mission.Id, t.Id, t.Title, t.Summary, t.Type, ApiStatus(mission.Status), t.Difficulty, t.EstimatedMinutes, t.Requirement, [RewardPreviewDto(Reward(t.RewardId))], t.PathId, t.RankId, t.ModuleId, t.LessonId, t.ExerciseId, catalog.Current.Manifest.ContentVersion, mission.AssignedForDate.ToString("yyyy-MM-dd"), null);
    }
    private MissionDetailDto MissionDetailDto(LearnerMission mission)
    {
        var summary = MissionSummaryDto(mission); var t = MissionTemplate(mission.MissionTemplateId);
        return new MissionDetailDto(summary.MissionId, summary.MissionTemplateId, summary.Title, summary.Summary, summary.Type, summary.Status, summary.Difficulty, summary.EstimatedMinutes, summary.Requirement, summary.RewardPreview, summary.PathId, summary.RankId, summary.ModuleId, summary.LessonId, summary.ExerciseId, summary.ContentVersion, summary.AssignedForDate, summary.DueDate, t.Objective, t.Instructions, [], new VerificationRuleDto(t.Verification.Method, t.Verification.Description, t.Verification.RequiredCheckId), [], null);
    }
    private async Task<ProgressSnapshotDto> SnapshotAsync(string learnerId)
    {
        var p = await db.LearnerProfiles.SingleAsync(x => x.LearnerId == learnerId); var r = CurrentRank(p);
        return new ProgressSnapshotDto(p.Level, p.CurrentXp, p.XpToNextLevel, p.TotalXp, r.Id, r.Label, p.CurrentStreakDays);
    }
    private void ApplyLevel(LearnerProfile p)
    {
        var levels = catalog.Current.RankRules.Levels.OrderBy(x => x.TotalXpRequired).ToList();
        var level = levels.Last(x => p.TotalXp >= x.TotalXpRequired);
        var next = levels.FirstOrDefault(x => x.TotalXpRequired > p.TotalXp);
        p.Level = level.Level;
        p.CurrentXp = p.TotalXp - level.TotalXpRequired;
        p.XpToNextLevel = next is null ? 0 : Math.Max(0, next.TotalXpRequired - p.TotalXp);
    }
    private static void ValidateCompletionVerification(MissionConfig template, CompleteMissionRequestDto request)
    {
        if (request.VerificationMethod != template.Verification.Method)
            throw new ApiException(422, "VERIFICATION_FAILED", $"Mission requires verification method {template.Verification.Method}.");
        if (!string.IsNullOrWhiteSpace(template.Verification.RequiredCheckId) && request.VerificationPayload?.CheckId != template.Verification.RequiredCheckId)
            throw new ApiException(422, "VERIFICATION_FAILED", "Verification checkId does not match this mission.");
        if (template.Verification.Method == "manual_dev_seed" && request.VerificationPayload?.ManualConfirmation != true)
            throw new ApiException(422, "VERIFICATION_FAILED", "Demo verification requires manual_dev_seed confirmation.");
    }
    private static bool IsUniqueConstraintViolation(DbUpdateException ex) => ex.InnerException?.Message.Contains("UNIQUE", StringComparison.OrdinalIgnoreCase) == true;
    private RankConfig CurrentRank(LearnerProfile p) => catalog.Current.Paths.Paths.SelectMany(x => x.Ranks).OrderBy(x => x.Order).FirstOrDefault(x => x.Id == p.CurrentRankId) ?? catalog.Current.Paths.Paths.SelectMany(x => x.Ranks).OrderBy(x => x.Order).First();
    private MissionConfig MissionTemplate(string id) => catalog.Current.Missions.Missions.Single(x => x.Id == id);
    private RewardConfig Reward(string id) => catalog.Current.Rewards.Rewards.Single(x => x.Id == id);
    private RewardPreviewDto RewardPreviewDto(RewardConfig r) => new(r.Id, r.Type, r.Label, r.Amount, r.SkillId);
    private RewardGrantedDto RewardGrantedDto(LearnerReward rr) { var r = Reward(rr.RewardId); return new(r.Id, r.Type, r.Label, r.Amount, r.SkillId, null, null, rr.Id, rr.AwardedAt, rr.SourceType, rr.SourceId, rr.RuleVersion); }
    private SkillProgressDto SkillDto(SkillProgress s) { var cfg = catalog.Current.Skills.Skills.Single(x => x.Id == s.SkillId); return new(s.SkillId, cfg.Label, cfg.Category, s.Level, s.Status, s.ProgressPoints, []); }
    private static string ApiStatus(string status) => status switch { MissionStatuses.Assigned => "available", MissionStatuses.Started => "in_progress", MissionStatuses.Completed => "completed", _ => status };
    private static void ValidateClientRequestId(string id) { if (!Guid.TryParse(id, out _)) throw new ApiException(400, "VALIDATION_ERROR", "clientRequestId must be a UUID."); }
    private static string Hash<T>(T value) => Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(JsonSerializer.Serialize(value, JsonOptions))));
    private static readonly JsonSerializerOptions JsonOptions = new(JsonSerializerDefaults.Web);
}

public sealed class ApiException(int status, string code, string message) : Exception(message)
{
    public int Status { get; } = status;
    public string Code { get; } = code;
}
