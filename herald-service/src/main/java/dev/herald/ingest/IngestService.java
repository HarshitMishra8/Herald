package dev.herald.ingest;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import dev.herald.api.dto.PublishEventRequest;
import dev.herald.config.HeraldProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

@Service
public class IngestService {

    private static final Logger log = LoggerFactory.getLogger(IngestService.class);

    private final KafkaTemplate<String, String> kafka;
    private final IdempotencyGuard idempotency;
    private final ObjectMapper json;
    private final String topic;
    private final Clock clock;
    private final Counter accepted;
    private final Counter duplicates;

    public IngestService(KafkaTemplate<String, String> kafka, IdempotencyGuard idempotency, ObjectMapper json,
                         HeraldProperties props, Clock clock, MeterRegistry meters) {
        this.kafka = kafka;
        this.idempotency = idempotency;
        this.json = json;
        this.topic = props.topics().events();
        this.clock = clock;
        this.accepted = meters.counter("herald.events.ingested", "result", "accepted");
        this.duplicates = meters.counter("herald.events.ingested", "result", "duplicate");
    }

    public IngestResult publish(PublishEventRequest req) {
        return publishAll(List.of(req)).getFirst();
    }

    /**
     * Sends everything first and then waits, so a batch of 500 costs roughly
     * one broker round trip instead of 500.
     */
    public List<IngestResult> publishAll(List<PublishEventRequest> requests) {
        Instant now = clock.instant();
        List<IngestResult> results = new ArrayList<>(requests.size());
        List<CompletableFuture<?>> pending = new ArrayList<>();
        List<String> pendingIds = new ArrayList<>();

        for (PublishEventRequest req : requests) {
            if (!idempotency.claim(req.eventId())) {
                duplicates.increment();
                results.add(new IngestResult(req.eventId(), true));
                continue;
            }
            EventEnvelope env = new EventEnvelope(req.eventId(), req.type(), req.userId(), req.source(),
                    req.occurredAt() != null ? req.occurredAt() : now, now, req.data());
            pending.add(kafka.send(topic, req.userId(), toJson(env)));
            pendingIds.add(req.eventId());
            results.add(new IngestResult(req.eventId(), false));
        }

        try {
            CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new)).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            pendingIds.forEach(idempotency::release);
            log.warn("publish to {} failed for {} events", topic, pendingIds.size(), e);
            throw new IngestUnavailableException("event bus unavailable, retry later", e);
        }
        accepted.increment(pendingIds.size());
        return results;
    }

    private String toJson(EventEnvelope env) {
        try {
            return json.writeValueAsString(env);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("event data is not serialisable", e);
        }
    }

    public record IngestResult(String eventId, boolean duplicate) {
    }
}
