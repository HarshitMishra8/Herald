package dev.herald.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "herald")
public record HeraldProperties(
        @DefaultValue Topics topics,
        @DefaultValue("24h") Duration idempotencyTtl) {

    public record Topics(
            @DefaultValue("herald.events") String events,
            @DefaultValue("herald.deliveries") String deliveries,
            @DefaultValue("6") int partitions) {
    }
}
