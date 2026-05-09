using System.Text.Json;
using SoftwareEdu.Api.Data;
using SoftwareEdu.Api.Domain;
using SoftwareEdu.Api.Dtos;

namespace SoftwareEdu.Api.Services;

public sealed class AnalyticsOutboxService(ProgressionDbContext db)
{
    public AnalyticsEventReceiptDto Add(string learnerId, string eventName, object payload)
    {
        var evt = new OutboxEvent
        {
            Id = $"evt-{Guid.NewGuid():N}",
            LearnerId = learnerId,
            EventName = eventName,
            PayloadJson = JsonSerializer.Serialize(payload),
            EmittedAt = DateTimeOffset.UtcNow
        };
        db.OutboxEvents.Add(evt);
        return new AnalyticsEventReceiptDto(evt.EventName, evt.Id, evt.EmittedAt);
    }
}
