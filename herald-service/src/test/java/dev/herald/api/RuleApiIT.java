package dev.herald.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import dev.herald.support.IntegrationTest;

class RuleApiIT extends IntegrationTest {

    private static Map<String, Object> rule(String name) {
        return Map.of(
                "name", name,
                "eventType", "order.shipped",
                "category", "orders",
                "priority", "NORMAL",
                "channels", List.of("PUSH", "SMS", "EMAIL"),
                "templateKey", "order-shipped");
    }

    @Test
    void createAndReadBack() {
        var created = http.postForEntity("/v1/rules", rule("shipped"), Map.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Object id = created.getBody().get("id");
        Map<?, ?> fetched = http.getForObject("/v1/rules/" + id, Map.class);
        assertThat(fetched.get("channels")).isEqualTo(List.of("PUSH", "SMS", "EMAIL"));
        assertThat(fetched.get("enabled")).isEqualTo(true);
    }

    @Test
    void duplicateNameIsConflict() {
        http.postForEntity("/v1/rules", rule("dup"), Map.class);

        var res = http.postForEntity("/v1/rules", rule("dup"), Map.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void emptyChannelListIsRejected() {
        var body = new java.util.HashMap<>(rule("bad"));
        body.put("channels", List.of());

        assertThat(http.postForEntity("/v1/rules", body, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unknownRuleIs404() {
        assertThat(http.getForEntity("/v1/rules/999", Map.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
