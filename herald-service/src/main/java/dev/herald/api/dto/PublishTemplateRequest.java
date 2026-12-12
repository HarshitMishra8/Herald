package dev.herald.api.dto;

import jakarta.validation.constraints.NotBlank;

public record PublishTemplateRequest(
        String subject,
        @NotBlank String body,
        boolean activate,
        String author) {
}
