package dev.herald.preference;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import dev.herald.common.Channel;

public record UserPreferences(
        String userId,
        ZoneId timeZone,
        LocalTime quietStart,
        LocalTime quietEnd,
        String email,
        String phone,
        List<String> pushTokens,
        Set<Channel> mutedChannels,
        Set<String> mutedCategories) {

    /** Users we've never heard of get no address and no quiet hours. */
    public static UserPreferences defaults(String userId) {
        return new UserPreferences(userId, ZoneId.of("UTC"), null, null, null, null, List.of(), Set.of(), Set.of());
    }

    public boolean hasQuietHours() {
        return quietStart != null && quietEnd != null && !quietStart.equals(quietEnd);
    }

    public boolean canReceive(Channel channel) {
        return switch (channel) {
            case PUSH -> !pushTokens.isEmpty();
            case SMS -> phone != null && !phone.isBlank();
            case EMAIL -> email != null && !email.isBlank();
            case IN_APP -> true;
        };
    }
}
