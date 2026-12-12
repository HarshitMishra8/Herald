package dev.herald.routing;

import java.util.List;

import dev.herald.common.Channel;
import dev.herald.common.Priority;

/**
 * Event type -> notification. {@code channels} is an ordered fallback chain:
 * we try the first channel and only move on if it can't be delivered.
 */
public record Rule(
        Long id,
        String name,
        String eventType,
        String category,
        Priority priority,
        List<Channel> channels,
        String templateKey,
        Integer digestWindowSeconds,
        boolean enabled) {

    public boolean isDigest() {
        return digestWindowSeconds != null && digestWindowSeconds > 0 && priority != Priority.CRITICAL;
    }
}
