package dev.herald.template;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.herald.common.Channel;
import dev.herald.common.NotFoundException;

@Service
public class TemplateService {

    private final TemplateRepository repo;
    private final TemplateRenderer renderer;

    // Active version lookups happen per delivery. Only the pointer is cached;
    // compiled templates are cached by id in the renderer.
    private final Map<String, Optional<Template>> activeCache = new ConcurrentHashMap<>();

    public TemplateService(TemplateRepository repo, TemplateRenderer renderer) {
        this.repo = repo;
        this.renderer = renderer;
    }

    public List<Template> versions(String key) {
        return repo.findByKey(key);
    }

    @Transactional
    public Template publish(String key, Channel channel, String subject, String body, boolean activate,
                            String createdBy) {
        renderer.validate(channel, subject, body);
        int version = repo.nextVersion(key, channel);
        Template created = repo.insert(key, channel, version, subject, body, createdBy);
        if (activate) {
            repo.activate(key, channel, version);
            activeCache.remove(cacheKey(key, channel));
            return repo.findVersion(key, channel, version).orElseThrow();
        }
        return created;
    }

    /** Also used for rollback: activate an older version. */
    @Transactional
    public Template activate(String key, Channel channel, int version) {
        repo.findVersion(key, channel, version)
                .orElseThrow(() -> new NotFoundException("template %s/%s v%d".formatted(key, channel, version)));
        repo.activate(key, channel, version);
        activeCache.remove(cacheKey(key, channel));
        return repo.findVersion(key, channel, version).orElseThrow();
    }

    public Optional<Template> active(String key, Channel channel) {
        return activeCache.computeIfAbsent(cacheKey(key, channel), k -> repo.findActive(key, channel));
    }

    public Optional<Template> version(String key, Channel channel, int version) {
        return repo.findVersion(key, channel, version);
    }

    public RenderedMessage render(Template template, Map<String, Object> context) {
        return renderer.render(template, context);
    }

    // Other nodes only learn about activations through this, so a rollback
    // takes up to 30s to reach every instance.
    @Scheduled(fixedDelay = 30_000)
    public void evictCache() {
        activeCache.clear();
    }

    private static String cacheKey(String key, Channel channel) {
        return key + "/" + channel;
    }
}
