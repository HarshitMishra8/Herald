package dev.herald.ingest;

import java.time.Instant;
import java.util.Map;

/**
 * What goes on the herald.events topic. Producers only see the REST shape
 * ({@link dev.herald.api.dto.PublishEventRequest}); this is the internal one.
 */
public record EventEnvelope(
        String eventId,
        String type,
        String userId,
        String source,
        Instant occurredAt,
        Instant receivedAt,
        Map<String, Object> data) {
}
