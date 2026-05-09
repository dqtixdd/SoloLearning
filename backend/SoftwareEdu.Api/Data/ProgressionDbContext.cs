using Microsoft.EntityFrameworkCore;
using SoftwareEdu.Api.Domain;

namespace SoftwareEdu.Api.Data;

public sealed class ProgressionDbContext(DbContextOptions<ProgressionDbContext> options) : DbContext(options)
{
    public DbSet<Learner> Learners => Set<Learner>();
    public DbSet<LearnerProfile> LearnerProfiles => Set<LearnerProfile>();
    public DbSet<LearnerMission> LearnerMissions => Set<LearnerMission>();
    public DbSet<XpTransaction> XpTransactions => Set<XpTransaction>();
    public DbSet<LearnerReward> LearnerRewards => Set<LearnerReward>();
    public DbSet<SkillProgress> SkillProgress => Set<SkillProgress>();
    public DbSet<IdempotencyRecord> IdempotencyRecords => Set<IdempotencyRecord>();
    public DbSet<OutboxEvent> OutboxEvents => Set<OutboxEvent>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.Entity<Learner>().HasKey(x => x.Id);
        modelBuilder.Entity<LearnerProfile>().HasKey(x => x.LearnerId);
        modelBuilder.Entity<LearnerMission>().HasKey(x => x.Id);
        modelBuilder.Entity<LearnerMission>().HasIndex(x => new { x.LearnerId, x.MissionTemplateId }).IsUnique();
        modelBuilder.Entity<XpTransaction>().HasKey(x => x.Id);
        modelBuilder.Entity<XpTransaction>().HasIndex(x => new { x.LearnerId, x.IdempotencyKey }).IsUnique();
        modelBuilder.Entity<XpTransaction>().HasIndex(x => new { x.LearnerId, x.SourceType, x.SourceId, x.Reason }).IsUnique();
        modelBuilder.Entity<LearnerReward>().HasKey(x => x.Id);
        modelBuilder.Entity<LearnerReward>().HasIndex(x => new { x.LearnerId, x.SourceType, x.SourceId, x.RewardId }).IsUnique();
        modelBuilder.Entity<SkillProgress>().HasKey(x => new { x.LearnerId, x.SkillId });
        modelBuilder.Entity<IdempotencyRecord>().HasKey(x => new { x.LearnerId, x.ClientRequestId });
        modelBuilder.Entity<OutboxEvent>().HasKey(x => x.Id);
    }
}
