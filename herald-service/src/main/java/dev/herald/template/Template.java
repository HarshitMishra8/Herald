package dev.herald.template;

import java.time.Instant;

import dev.herald.common.Channel;

/** One immutable version of a template. Editing means creating version n+1. */
public record Template(
        long id,
        String key,
        Channel channel,
        int version,
        String subject,
        String body,
        boolean active,
        String createdBy,
        Instant createdAt) {
}
