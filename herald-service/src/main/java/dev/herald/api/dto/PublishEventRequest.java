package dev.herald.api.dto;

import java.time.Instant;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PublishEventRequest(
        @NotBlank @Size(max = 128) String eventId,
        @NotBlank @Pattern(regexp = "[a-z0-9_.-]+", message = "lowercase, dots and dashes only") String type,
        @NotBlank @Size(max = 128) String userId,
        @Size(max = 64) String source,
        Instant occurredAt,
        @NotNull Map<String, Object> data) {
}
