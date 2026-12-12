package dev.herald.preference;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import dev.herald.common.Channel;
import dev.herald.common.SqlArrays;

@Repository
public class PreferenceRepository {

    private final JdbcClient jdbc;

    public PreferenceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UserPreferences> find(String userId) {
        return jdbc.sql("select * from user_preferences where user_id = ?").param(userId)
                .query(PreferenceRepository::map).optional();
    }

    public void upsert(UserPreferences p) {
        jdbc.sql("""
                        insert into user_preferences (user_id, time_zone, quiet_start, quiet_end, email, phone,
                                                      push_tokens, muted_channels, muted_categories, updated_at)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, now())
                        on conflict (user_id) do update set
                            time_zone = excluded.time_zone, quiet_start = excluded.quiet_start,
                            quiet_end = excluded.quiet_end, email = excluded.email, phone = excluded.phone,
                            push_tokens = excluded.push_tokens, muted_channels = excluded.muted_channels,
                            muted_categories = excluded.muted_categories, updated_at = now()""")
                .params(p.userId(), p.timeZone().getId(),
                        p.quietStart() == null ? null : Time.valueOf(p.quietStart()),
                        p.quietEnd() == null ? null : Time.valueOf(p.quietEnd()),
                        p.email(), p.phone(),
                        SqlArrays.toArray(p.pushTokens()),
                        SqlArrays.toArray(p.mutedChannels().stream().toList()),
                        SqlArrays.toArray(p.mutedCategories().stream().toList()))
                .update();
    }

    private static UserPreferences map(ResultSet rs, int row) throws SQLException {
        Time qs = rs.getTime("quiet_start");
        Time qe = rs.getTime("quiet_end");
        var muted = SqlArrays.enums(rs, "muted_channels", Channel.class);
        return new UserPreferences(
                rs.getString("user_id"),
                ZoneId.of(rs.getString("time_zone")),
                qs == null ? null : qs.toLocalTime(),
                qe == null ? null : qe.toLocalTime(),
                rs.getString("email"),
                rs.getString("phone"),
                SqlArrays.strings(rs, "push_tokens"),
                muted.isEmpty() ? EnumSet.noneOf(Channel.class) : EnumSet.copyOf(muted),
                new HashSet<>(SqlArrays.strings(rs, "muted_categories")));
    }
}
