using Microsoft.EntityFrameworkCore;
using SoftwareEdu.Api.Config;
using SoftwareEdu.Api.Data;
using SoftwareEdu.Api.Endpoints;
using SoftwareEdu.Api.Services;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddProblemDetails();
builder.Services.AddDbContext<ProgressionDbContext>(options =>
    options.UseSqlite(builder.Configuration.GetConnectionString("ProgressionDb")));
builder.Services.Configure<ProgressionConfigOptions>(builder.Configuration.GetSection("ProgressionConfig"));
builder.Services.AddSingleton<ProgressionConfigCatalog>();
builder.Services.AddScoped<DemoLearnerResolver>();
builder.Services.AddScoped<ProgressionService>();
builder.Services.AddScoped<AnalyticsOutboxService>();

var app = builder.Build();

using (var scope = app.Services.CreateScope())
{
    var catalog = scope.ServiceProvider.GetRequiredService<ProgressionConfigCatalog>();
    catalog.ValidateOrThrow();

    var db = scope.ServiceProvider.GetRequiredService<ProgressionDbContext>();
    db.Database.EnsureCreated();
    await DemoSeed.EnsureSeededAsync(db, catalog);
}

app.UseExceptionHandler("/error");
app.MapLearningPathEndpoints();
app.MapLearnerEndpoints();
app.MapMissionEndpoints();

app.Run();
