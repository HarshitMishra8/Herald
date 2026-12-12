package dev.herald.api.dto;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.herald.common.Channel;
import dev.herald.preference.UserPreferences;
import jakarta.validation.constraints.Email;

public record PreferencesRequest(
        String timeZone,
        LocalTime quietStart,
        LocalTime quietEnd,
        @Email String email,
        String phone,
        List<String> pushTokens,
        Set<Channel> mutedChannels,
        Set<String> mutedCategories) {

    public UserPreferences toPreferences(String userId) {
        return new UserPreferences(
                userId,
                ZoneId.of(timeZone == null ? "UTC" : timeZone),
                quietStart,
                quietEnd,
                email,
                phone,
                pushTokens == null ? List.of() : List.copyOf(pushTokens),
                mutedChannels == null || mutedChannels.isEmpty() ? EnumSet.noneOf(Channel.class) : EnumSet.copyOf(mutedChannels),
                mutedCategories == null ? Set.of() : new HashSet<>(mutedCategories));
    }
}
