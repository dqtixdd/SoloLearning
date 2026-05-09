using Microsoft.EntityFrameworkCore;
using SoftwareEdu.Api.Data;
using SoftwareEdu.Api.Domain;

namespace SoftwareEdu.Api.Services;

public sealed class DemoLearnerResolver(ProgressionDbContext db)
{
    public const string DemoLearnerId = "learner-demo-internal";
    public async Task<Learner> ResolveAsync() => await db.Learners.SingleAsync(x => x.Id == DemoLearnerId);
}

public static class DemoSeed
{
    public static async Task EnsureSeededAsync(ProgressionDbContext db, Config.ProgressionConfigCatalog catalog)
    {
        if (!await db.Learners.AnyAsync(x => x.Id == DemoLearnerResolver.DemoLearnerId))
        {
            db.Learners.Add(new Learner { Id = DemoLearnerResolver.DemoLearnerId });
            db.LearnerProfiles.Add(new LearnerProfile { LearnerId = DemoLearnerResolver.DemoLearnerId });
            await db.SaveChangesAsync();
        }
    }
}
