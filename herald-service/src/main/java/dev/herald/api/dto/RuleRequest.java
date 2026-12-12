package dev.herald.api.dto;

import java.util.List;

import dev.herald.common.Channel;
import dev.herald.common.Priority;
import dev.herald.routing.Rule;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RuleRequest(
        @NotBlank String name,
        @NotBlank String eventType,
        @NotBlank String category,
        @NotNull Priority priority,
        @NotEmpty List<@NotNull Channel> channels,
        @NotBlank String templateKey,
        @Positive @Max(86_400) Integer digestWindowSeconds,
        Boolean enabled) {

    public Rule toRule() {
        return new Rule(null, name, eventType, category, priority, List.copyOf(channels), templateKey,
                digestWindowSeconds, enabled == null || enabled);
    }
}
