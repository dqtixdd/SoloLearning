using System.Text.Json;
using System.Text.Json.Serialization;
using Microsoft.Extensions.Options;

namespace SoftwareEdu.Api.Config;

public sealed class ProgressionConfigOptions
{
    public string RootPath { get; set; } = "../../../../../config/progression";
    public string EnvironmentName { get; set; } = "Development";
}

public sealed class ProgressionConfigCatalog
{
    private readonly ProgressionConfigOptions _options;
    private readonly Lazy<ProgressionBundle> _bundle;
    private static readonly JsonSerializerOptions JsonOptions = new(JsonSerializerDefaults.Web)
    {
        PropertyNameCaseInsensitive = true,
        Converters = { new JsonStringEnumConverter() }
    };

    public ProgressionConfigCatalog(IOptions<ProgressionConfigOptions> options)
    {
        _options = options.Value;
        _bundle = new Lazy<ProgressionBundle>(Load);
    }

    public ProgressionBundle Current => _bundle.Value;
    public void ValidateOrThrow() => _ = Current;

    private ProgressionBundle Load()
    {
        var root = Path.GetFullPath(Path.Combine(AppContext.BaseDirectory, _options.RootPath));
        var manifest = Read<ProgressionManifest>(root, "progression-manifest.json");
        var paths = Read<PathsFile>(root, manifest.Files.Paths);
        var missions = Read<MissionsFile>(root, manifest.Files.Missions);
        var rewards = Read<RewardsFile>(root, manifest.Files.Rewards);
        var xpRules = Read<XpRulesFile>(root, manifest.Files.XpRules);
        var rankRules = Read<RankRulesFile>(root, manifest.Files.RankRules);
        var skills = Read<SkillsFile>(root, manifest.Files.Skills);
        var challengeGates = Read<ChallengeGatesFile>(root, manifest.Files.ChallengeGates);
        var streakRules = Read<StreakRulesFile>(root, manifest.Files.StreakRules);

        var errors = new List<string>();
        RequireEnvelope(manifest.SchemaVersion, manifest.RuleSetVersion, manifest.ContentVersion, "progression-manifest", errors);
        RequireEnvelope(paths.SchemaVersion, paths.RuleSetVersion, paths.ContentVersion, "paths", errors, manifest);
        RequireEnvelope(missions.SchemaVersion, missions.RuleSetVersion, missions.ContentVersion, "missions", errors, manifest);
        RequireEnvelope(rewards.SchemaVersion, rewards.RuleSetVersion, rewards.ContentVersion, "rewards", errors, manifest);
        RequireEnvelope(xpRules.SchemaVersion, xpRules.RuleSetVersion, xpRules.ContentVersion, "xp-rules", errors, manifest);
        RequireEnvelope(rankRules.SchemaVersion, rankRules.RuleSetVersion, rankRules.ContentVersion, "rank-rules", errors, manifest);
        RequireEnvelope(skills.SchemaVersion, skills.RuleSetVersion, skills.ContentVersion, "skills", errors, manifest);
        RequireEnvelope(challengeGates.SchemaVersion, challengeGates.RuleSetVersion, challengeGates.ContentVersion, "challenge-gates", errors, manifest);
        RequireEnvelope(streakRules.SchemaVersion, streakRules.RuleSetVersion, streakRules.ContentVersion, "streak-rules", errors, manifest);

        RequireUnique(paths.Paths.Select(x => x.Id), "path", errors);
        RequireUnique(missions.Missions.Select(x => x.Id), "mission", errors);
        RequireUnique(rewards.Rewards.Select(x => x.Id), "reward", errors);
        RequireUnique(skills.Skills.Select(x => x.Id), "skill", errors);
        RequireUnique(challengeGates.Gates.Select(x => x.Id), "challenge gate", errors);

        foreach (var path in paths.Paths)
        {
            RequireNonBlank(path.Id, "path.id", errors);
            RequireNonBlank(path.Slug, $"path {path.Id}.slug", errors);
            RequireAllowed(path.Status, ["active", "draft", "retired"], $"path {path.Id}.status", errors);
            if (path.Ranks.Count == 0) errors.Add($"Path {path.Id} must contain at least one rank.");
            RequireUnique(path.Ranks.Select(x => x.Id), $"rank in path {path.Id}", errors);
            foreach (var rank in path.Ranks)
            {
                if (rank.MinimumXp < 0) errors.Add($"Rank {rank.Id} minimumXp cannot be negative.");
                RequireUnique(rank.Modules.Select(x => x.Id), $"module in rank {rank.Id}", errors);
            }
        }

        foreach (var mission in missions.Missions)
        {
            RequireNonBlank(mission.Id, "mission.id", errors);
            if (!paths.Paths.Any(p => p.Id == mission.PathId)) errors.Add($"Mission {mission.Id} references missing path {mission.PathId}.");
            var path = paths.Paths.SingleOrDefault(p => p.Id == mission.PathId);
            if (path is not null && !path.Ranks.Any(r => r.Id == mission.RankId)) errors.Add($"Mission {mission.Id} references missing rank {mission.RankId}.");
            if (path is not null && !path.Ranks.SelectMany(r => r.Modules).Any(m => m.Id == mission.ModuleId)) errors.Add($"Mission {mission.Id} references missing module {mission.ModuleId}.");
            if (!rewards.Rewards.Any(r => r.Id == mission.RewardId)) errors.Add($"Mission {mission.Id} references missing reward {mission.RewardId}.");
            RequireAllowed(mission.Type, ["lesson", "exercise", "quiz", "project_task", "challenge_prep", "challenge"], $"mission {mission.Id}.type", errors);
            RequireAllowed(mission.Requirement, ["required", "optional"], $"mission {mission.Id}.requirement", errors);
            if (mission.Verification.Method == "manual_mvp") errors.Add($"Mission {mission.Id} uses deprecated verification method manual_mvp; use manual_dev_seed.");
            if (mission.Verification.Method == "manual_dev_seed" && _options.EnvironmentName.Equals("Production", StringComparison.OrdinalIgnoreCase)) errors.Add("manual_dev_seed is not allowed in Production config.");
            if (mission.Verification.Method == "manual_dev_seed" && string.IsNullOrWhiteSpace(mission.Verification.RequiredCheckId)) errors.Add($"Mission {mission.Id} manual_dev_seed requires requiredCheckId.");
        }

        foreach (var reward in rewards.Rewards)
        {
            RequireAllowed(reward.Type, ["xp", "skill", "badge", "rank", "module"], $"reward {reward.Id}.type", errors);
            if (reward.Amount is < 0) errors.Add($"Reward {reward.Id} amount cannot be negative.");
            if (reward.SkillId is not null && !skills.Skills.Any(s => s.Id == reward.SkillId)) errors.Add($"Reward {reward.Id} references missing skill {reward.SkillId}.");
        }

        foreach (var gate in challengeGates.Gates)
        {
            RequireNonBlank(gate.Id, "challenge gate.id", errors);
            RequireNonBlank(gate.PathId, $"challenge gate {gate.Id}.pathId", errors);
            RequireNonBlank(gate.RankId, $"challenge gate {gate.Id}.rankId", errors);

            var path = paths.Paths.SingleOrDefault(p => p.Id == gate.PathId);
            if (path is null)
            {
                errors.Add($"Challenge gate {gate.Id} references missing path {gate.PathId}.");
            }
            else
            {
                var rank = path.Ranks.SingleOrDefault(r => r.Id == gate.RankId);
                if (rank is null)
                {
                    errors.Add($"Challenge gate {gate.Id} references missing rank {gate.RankId} in path {gate.PathId}.");
                }
                else if (!string.IsNullOrWhiteSpace(gate.ModuleId) && !rank.Modules.Any(m => m.Id == gate.ModuleId))
                {
                    errors.Add($"Challenge gate {gate.Id} references missing module {gate.ModuleId} in rank {gate.RankId}.");
                }
            }

            if (gate.RequiredXp < 0) errors.Add($"Challenge gate {gate.Id} requiredXp cannot be negative.");
            RequireAllowed(gate.Behavior, ["strict_blocker", "soft_recommendation"], $"challenge gate {gate.Id}.behavior", errors);
        }

        if (xpRules.CompletionXpCapPerMission <= 0) errors.Add("xp-rules completionXpCapPerMission must be positive.");
        RequireAllowed(xpRules.DuplicateCompletionBehavior, ["same_client_request_id_replays_different_id_rejects"], "xp-rules duplicateCompletionBehavior", errors);

        if (rankRules.Levels.Count == 0) errors.Add("rank-rules must contain at least one level threshold.");
        if (rankRules.Levels.OrderBy(x => x.Level).Select(x => x.TotalXpRequired).Zip(rankRules.Levels.OrderBy(x => x.Level).Skip(1).Select(x => x.TotalXpRequired), (a, b) => b <= a).Any(x => x))
        {
            errors.Add("rank-rules level thresholds must be strictly increasing.");
        }
        if (streakRules.GraceDays < 0) errors.Add("streak-rules graceDays cannot be negative.");
        if (streakRules.MeaningfulActionFacts.Count == 0) errors.Add("streak-rules meaningfulActionFacts must not be empty.");

        if (errors.Count > 0) throw new InvalidOperationException("Progression config validation failed: " + string.Join(" ", errors));
        return new ProgressionBundle(manifest, paths, missions, rewards, xpRules, rankRules, skills, challengeGates, streakRules);
    }

    private static T Read<T>(string root, string file)
    {
        var path = Path.Combine(root, file);
        if (!File.Exists(path)) throw new FileNotFoundException($"Missing progression config file {file}", path);
        return JsonSerializer.Deserialize<T>(File.ReadAllText(path), JsonOptions) ?? throw new InvalidOperationException($"Could not deserialize {file}");
    }

    private static void RequireUnique(IEnumerable<string> ids, string label, List<string> errors)
    {
        foreach (var dup in ids.GroupBy(x => x).Where(g => g.Count() > 1).Select(g => g.Key)) errors.Add($"Duplicate {label} id {dup}.");
    }

    private static void RequireEnvelope(string schemaVersion, string ruleSetVersion, string contentVersion, string label, List<string> errors, ProgressionManifest? manifest = null)
    {
        RequireNonBlank(schemaVersion, $"{label}.schemaVersion", errors);
        RequireNonBlank(ruleSetVersion, $"{label}.ruleSetVersion", errors);
        RequireNonBlank(contentVersion, $"{label}.contentVersion", errors);
        if (manifest is null) return;
        if (ruleSetVersion != manifest.RuleSetVersion) errors.Add($"{label} ruleSetVersion {ruleSetVersion} does not match manifest {manifest.RuleSetVersion}.");
        if (contentVersion != manifest.ContentVersion) errors.Add($"{label} contentVersion {contentVersion} does not match manifest {manifest.ContentVersion}.");
    }

    private static void RequireNonBlank(string? value, string label, List<string> errors)
    {
        if (string.IsNullOrWhiteSpace(value)) errors.Add($"{label} is required.");
    }

    private static void RequireAllowed(string value, string[] allowed, string label, List<string> errors)
    {
        if (!allowed.Contains(value)) errors.Add($"{label} has unsupported value {value}.");
    }
}

public sealed record ProgressionBundle(ProgressionManifest Manifest, PathsFile Paths, MissionsFile Missions, RewardsFile Rewards, XpRulesFile XpRules, RankRulesFile RankRules, SkillsFile Skills, ChallengeGatesFile ChallengeGates, StreakRulesFile StreakRules);
public sealed record ProgressionManifest(string SchemaVersion, string RuleSetVersion, string ContentVersion, DateTimeOffset EffectiveFrom, ManifestFiles Files);
public sealed record ManifestFiles(string Paths, string Missions, string Rewards, string XpRules, string RankRules, string Skills, string ChallengeGates, string StreakRules);
public sealed record PathsFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<PathConfig> Paths);
public sealed record PathConfig(string Id, string Slug, string Title, string Subtitle, string Outcome, string Difficulty, string Status, int EstimatedWeeks, string GateBehaviorDefault, List<RankConfig> Ranks);
public sealed record RankConfig(string Id, string Label, string Goal, int Order, int MinimumXp, List<ModuleConfig> Modules);
public sealed record ModuleConfig(string Id, string Title, string Kind, int Order);
public sealed record MissionsFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<MissionConfig> Missions);
public sealed record MissionConfig(string Id, string PathId, string RankId, string ModuleId, string? LessonId, string? ExerciseId, string Title, string Summary, string Objective, string Type, string Difficulty, int EstimatedMinutes, string Requirement, string RewardId, VerificationConfig Verification, List<string> Instructions, bool AssignOnPathStart);
public sealed record VerificationConfig(string Method, string Description, string? RequiredCheckId);
public sealed record RewardsFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<RewardConfig> Rewards);
public sealed record RewardConfig(string Id, string Type, string Label, int? Amount, string? SkillId);
public sealed record XpRulesFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, int CompletionXpCapPerMission, string DuplicateCompletionBehavior);
public sealed record RankRulesFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<LevelThreshold> Levels);
public sealed record LevelThreshold(int Level, int TotalXpRequired, int XpToNextLevel);
public sealed record SkillsFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<SkillConfig> Skills);
public sealed record SkillConfig(string Id, string Label, string Category, int UnlockPoints);
public sealed record ChallengeGatesFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<ChallengeGateConfig> Gates);
public sealed record ChallengeGateConfig(string Id, string PathId, string RankId, string? ModuleId, int RequiredXp, string Behavior);
public sealed record StreakRulesFile(string SchemaVersion, string RuleSetVersion, string ContentVersion, List<string> MeaningfulActionFacts, int GraceDays);
