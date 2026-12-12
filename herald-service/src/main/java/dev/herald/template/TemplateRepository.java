package dev.herald.template;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import dev.herald.common.Channel;

@Repository
class TemplateRepository {

    private final JdbcClient jdbc;

    TemplateRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Template> findByKey(String key) {
        return jdbc.sql("select * from templates where template_key = ? order by channel, version")
                .param(key).query(TemplateRepository::map).list();
    }

    Optional<Template> findActive(String key, Channel channel) {
        return jdbc.sql("select * from templates where template_key = ? and channel = ? and active")
                .params(key, channel.name()).query(TemplateRepository::map).optional();
    }

    Optional<Template> findVersion(String key, Channel channel, int version) {
        return jdbc.sql("select * from templates where template_key = ? and channel = ? and version = ?")
                .params(key, channel.name(), version).query(TemplateRepository::map).optional();
    }

    /**
     * Takes a transaction-scoped advisory lock on (key, channel) so two
     * concurrent publishes can't both compute the same next version.
     */
    int nextVersion(String key, Channel channel) {
        jdbc.sql("select pg_advisory_xact_lock(hashtext(?))").param(key + "/" + channel).query().singleRow();
        return jdbc.sql("select coalesce(max(version), 0) + 1 from templates where template_key = ? and channel = ?")
                .params(key, channel.name()).query(Integer.class).single();
    }

    Template insert(String key, Channel channel, int version, String subject, String body, String createdBy) {
        long id = jdbc.sql("""
                        insert into templates (template_key, channel, version, subject, body, created_by)
                        values (?, ?, ?, ?, ?, ?) returning id""")
                .params(key, channel.name(), version, subject, body, createdBy)
                .query(Long.class).single();
        return jdbc.sql("select * from templates where id = ?").param(id).query(TemplateRepository::map).single();
    }

    void activate(String key, Channel channel, int version) {
        jdbc.sql("update templates set active = false where template_key = ? and channel = ? and active")
                .params(key, channel.name()).update();
        jdbc.sql("update templates set active = true where template_key = ? and channel = ? and version = ?")
                .params(key, channel.name(), version).update();
    }

    private static Template map(ResultSet rs, int row) throws SQLException {
        return new Template(
                rs.getLong("id"),
                rs.getString("template_key"),
                Channel.valueOf(rs.getString("channel")),
                rs.getInt("version"),
                rs.getString("subject"),
                rs.getString("body"),
                rs.getBoolean("active"),
                rs.getString("created_by"),
                rs.getTimestamp("created_at").toInstant());
    }
}
