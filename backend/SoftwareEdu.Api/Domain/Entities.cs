namespace SoftwareEdu.Api.Domain;

public sealed class Learner
{
    public string Id { get; set; } = default!;
    public string DisplayName { get; set; } = "Demo Learner";
    public string UserTier { get; set; } = "internal_test";
    public bool IsInternal { get; set; } = true;
    public DateTimeOffset CreatedAt { get; set; } = DateTimeOffset.UtcNow;
}

public sealed class LearnerProfile
{
    public string LearnerId { get; set; } = default!;
    public string? ActivePathId { get; set; }
    public string? CurrentRankId { get; set; }
    public string? CurrentModuleId { get; set; }
    public int Level { get; set; } = 1;
    public int TotalXp { get; set; }
    public int CurrentXp { get; set; }
    public int XpToNextLevel { get; set; } = 100;
    public int CurrentStreakDays { get; set; }
    public DateOnly? LastMeaningfulActionDate { get; set; }
    public DateTimeOffset UpdatedAt { get; set; } = DateTimeOffset.UtcNow;
}

public sealed class LearnerMission
{
    public string Id { get; set; } = default!;
    public string LearnerId { get; set; } = default!;
    public string MissionTemplateId { get; set; } = default!;
    public string Status { get; set; } = MissionStatuses.Assigned;
    public DateOnly AssignedForDate { get; set; } = DateOnly.FromDateTime(DateTime.UtcNow);
    public DateTimeOffset AssignedAt { get; set; } = DateTimeOffset.UtcNow;
    public DateTimeOffset? StartedAt { get; set; }
    public DateTimeOffset? CompletedAt { get; set; }
    public string? StartClientRequestId { get; set; }
    public string? CompleteClientRequestId { get; set; }
    public string? CompletionResponseJson { get; set; }
}

public sealed class XpTransaction
{
    public string Id { get; set; } = default!;
    public string LearnerId { get; set; } = default!;
    public string SourceType { get; set; } = "mission";
    public string SourceId { get; set; } = default!;
    public int Amount { get; set; }
    public string Reason { get; set; } = "mission_completion";
    public string IdempotencyKey { get; set; } = default!;
    public string RuleVersion { get; set; } = default!;
    public DateTimeOffset CreatedAt { get; set; } = DateTimeOffset.UtcNow;
}

public sealed class LearnerReward
{
    public string Id { get; set; } = default!;
    public string LearnerId { get; set; } = default!;
    public string RewardId { get; set; } = default!;
    public string SourceType { get; set; } = "mission";
    public string SourceId { get; set; } = default!;
    public string RuleVersion { get; set; } = default!;
    public DateTimeOffset AwardedAt { get; set; } = DateTimeOffset.UtcNow;
}

public sealed class SkillProgress
{
    public string LearnerId { get; set; } = default!;
    public string SkillId { get; set; } = default!;
    public int Level { get; set; }
    public string Status { get; set; } = "locked";
    public int ProgressPoints { get; set; }
}

public sealed class IdempotencyRecord
{
    public string LearnerId { get; set; } = default!;
    public string ClientRequestId { get; set; } = default!;
    public string ActionName { get; set; } = default!;
    public string PayloadHash { get; set; } = default!;
    public string? ResponseJson { get; set; }
    public DateTimeOffset CreatedAt { get; set; } = DateTimeOffset.UtcNow;
}

public sealed class OutboxEvent
{
    public string Id { get; set; } = default!;
    public string LearnerId { get; set; } = default!;
    public string EventName { get; set; } = default!;
    public string PayloadJson { get; set; } = default!;
    public DateTimeOffset EmittedAt { get; set; } = DateTimeOffset.UtcNow;
    public DateTimeOffset? DispatchedAt { get; set; }
}

public static class MissionStatuses
{
    public const string Assigned = "assigned";
    public const string Started = "started";
    public const string Completed = "completed";
}
