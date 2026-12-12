package dev.herald.routing;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import dev.herald.common.Channel;
import dev.herald.common.Priority;
import dev.herald.common.SqlArrays;

@Repository
public class RuleRepository {

    private final JdbcClient jdbc;

    public RuleRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Rule> findAll() {
        return jdbc.sql("select * from rules order by id").query(RuleRepository::map).list();
    }

    public List<Rule> findEnabled() {
        return jdbc.sql("select * from rules where enabled order by id").query(RuleRepository::map).list();
    }

    public Optional<Rule> findById(long id) {
        return jdbc.sql("select * from rules where id = ?").param(id).query(RuleRepository::map).optional();
    }

    public Rule insert(Rule r) {
        long id = jdbc.sql("""
                        insert into rules (name, event_type, category, priority, channels, template_key,
                                           digest_window_seconds, enabled)
                        values (?, ?, ?, ?, ?, ?, ?, ?)
                        returning id""")
                .params(r.name(), r.eventType(), r.category(), r.priority().name(),
                        SqlArrays.toArray(r.channels()), r.templateKey(), r.digestWindowSeconds(), r.enabled())
                .query(Long.class).single();
        return findById(id).orElseThrow();
    }

    public boolean update(long id, Rule r) {
        int n = jdbc.sql("""
                        update rules set name = ?, event_type = ?, category = ?, priority = ?, channels = ?,
                               template_key = ?, digest_window_seconds = ?, enabled = ?, updated_at = now()
                        where id = ?""")
                .params(r.name(), r.eventType(), r.category(), r.priority().name(),
                        SqlArrays.toArray(r.channels()), r.templateKey(), r.digestWindowSeconds(), r.enabled(), id)
                .update();
        return n == 1;
    }

    public boolean delete(long id) {
        return jdbc.sql("delete from rules where id = ?").param(id).update() == 1;
    }

    private static Rule map(ResultSet rs, int row) throws SQLException {
        int window = rs.getInt("digest_window_seconds");
        return new Rule(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("event_type"),
                rs.getString("category"),
                Priority.valueOf(rs.getString("priority")),
                SqlArrays.enums(rs, "channels", Channel.class),
                rs.getString("template_key"),
                rs.wasNull() ? null : window,
                rs.getBoolean("enabled"));
    }
}
