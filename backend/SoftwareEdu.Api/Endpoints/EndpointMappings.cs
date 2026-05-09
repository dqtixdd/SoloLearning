using Microsoft.AspNetCore.Diagnostics;
using SoftwareEdu.Api.Dtos;
using SoftwareEdu.Api.Services;

namespace SoftwareEdu.Api.Endpoints;

public static class EndpointMappings
{
    public static void MapLearningPathEndpoints(this WebApplication app)
    {
        app.MapGet("/api/learning-paths", (ProgressionService progression) => progression.GetLearningPaths());
    }

    public static void MapLearnerEndpoints(this WebApplication app)
    {
        app.MapPost("/api/learners/me/path-selection", async (SelectPathRequestDto request, DemoLearnerResolver resolver, ProgressionService progression) =>
        {
            var learner = await resolver.ResolveAsync();
            return Results.Ok(await progression.SelectPathAsync(learner.Id, request));
        });
        app.MapGet("/api/learners/me/dashboard", async (DemoLearnerResolver resolver, ProgressionService progression) =>
        {
            var learner = await resolver.ResolveAsync();
            return Results.Ok(await progression.GetDashboardAsync(learner.Id));
        });
        app.MapGet("/api/learners/me/profile", async (DemoLearnerResolver resolver, ProgressionService progression) =>
        {
            var learner = await resolver.ResolveAsync();
            return Results.Ok((await progression.GetDashboardAsync(learner.Id)).Learner);
        });
    }

    public static void MapMissionEndpoints(this WebApplication app)
    {
        app.MapGet("/api/learners/me/missions/{missionId}", async (string missionId, DemoLearnerResolver resolver, ProgressionService progression) =>
        {
            var learner = await resolver.ResolveAsync();
            return Results.Ok(await progression.GetMissionDetailAsync(learner.Id, missionId));
        });
        app.MapPost("/api/learners/me/missions/{missionId}/start", async (string missionId, StartMissionRequestDto request, DemoLearnerResolver resolver, ProgressionService progression) =>
        {
            var learner = await resolver.ResolveAsync();
            return Results.Ok(await progression.StartMissionAsync(learner.Id, missionId, request));
        });
        app.MapPost("/api/learners/me/missions/{missionId}/complete", async (string missionId, CompleteMissionRequestDto request, DemoLearnerResolver resolver, ProgressionService progression) =>
        {
            var learner = await resolver.ResolveAsync();
            return Results.Ok(await progression.CompleteMissionAsync(learner.Id, missionId, request));
        });

        app.Map("/error", (HttpContext context) =>
        {
            var feature = context.Features.Get<IExceptionHandlerFeature>();
            if (feature?.Error is ApiException api)
            {
                return Results.Problem(title: api.Code, detail: api.Message, statusCode: api.Status, extensions: new Dictionary<string, object?> { ["code"] = api.Code, ["message"] = api.Message });
            }
            return Results.Problem(title: "SERVER_ERROR", detail: "An unexpected server error occurred.", statusCode: 500, extensions: new Dictionary<string, object?> { ["code"] = "SERVER_ERROR", ["message"] = "An unexpected server error occurred." });
        });
    }
}
