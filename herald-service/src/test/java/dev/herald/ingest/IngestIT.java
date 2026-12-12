package dev.herald.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.http.HttpStatus;

import dev.herald.support.IntegrationTest;

class IngestIT extends IntegrationTest {

    @Autowired
    KafkaProperties kafkaProps;

    private Map<String, Object> event(String id) {
        return Map.of("eventId", id, "type", "order.shipped", "userId", "u-1", "data", Map.of("orderId", "A1"));
    }

    @Test
    void acceptedEventLandsOnTopicKeyedByUser() {
        String id = UUID.randomUUID().toString();

        var res = http.postForEntity("/v1/events", event(id), Map.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(res.getBody()).containsEntry("duplicate", false);

        try (var consumer = consumer()) {
            consumer.subscribe(List.of("herald.events"));
            ConsumerRecord<String, String> found = null;
            long deadline = System.currentTimeMillis() + 15_000;
            while (found == null && System.currentTimeMillis() < deadline) {
                for (var r : consumer.poll(Duration.ofMillis(500))) {
                    if (r.value().contains(id)) {
                        found = r;
                    }
                }
            }
            assertThat(found).isNotNull();
            assertThat(found.key()).isEqualTo("u-1");
            assertThat(found.value()).contains("\"type\":\"order.shipped\"").contains("\"receivedAt\"");
        }
    }

    @Test
    void sameEventIdTwiceIsFlaggedDuplicate() {
        String id = UUID.randomUUID().toString();

        http.postForEntity("/v1/events", event(id), Map.class);
        var second = http.postForEntity("/v1/events", event(id), Map.class);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(second.getBody()).containsEntry("duplicate", true);
    }

    @Test
    void invalidEventIsRejected() {
        var res = http.postForEntity("/v1/events",
                Map.of("eventId", "x", "type", "Has Spaces", "userId", "u-1", "data", Map.of()), Map.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void batchReportsDuplicatesPerEvent() {
        String a = UUID.randomUUID().toString();
        String b = UUID.randomUUID().toString();
        http.postForEntity("/v1/events", event(a), Map.class);

        var res = http.postForEntity("/v1/events/batch", List.of(event(a), event(b)), List.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(res.getBody()).extracting(r -> ((Map<?, ?>) r).get("duplicate")).containsExactly(true, false);
    }

    private KafkaConsumer<String, String> consumer() {
        Map<String, Object> cfg = kafkaProps.buildConsumerProperties(null);
        cfg.put(ConsumerConfig.GROUP_ID_CONFIG, "it-" + UUID.randomUUID());
        cfg.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new KafkaConsumer<>(cfg, new StringDeserializer(), new StringDeserializer());
    }
}
