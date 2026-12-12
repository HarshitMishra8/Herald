package dev.herald.routing;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import dev.herald.common.NotFoundException;

/**
 * Rules are read on every event, so the router works off an in-memory
 * snapshot grouped by event type. Writes on this node refresh it
 * immediately; other nodes pick changes up within the refresh interval.
 */
@Service
public class RuleService {

    private final RuleRepository repo;
    private volatile Map<String, List<Rule>> byEventType = Map.of();

    public RuleService(RuleRepository repo) {
        this.repo = repo;
        refresh();
    }

    public List<Rule> forEventType(String eventType) {
        return byEventType.getOrDefault(eventType, List.of());
    }

    public List<Rule> all() {
        return repo.findAll();
    }

    public Optional<Rule> get(long id) {
        return repo.findById(id);
    }

    public Rule create(Rule rule) {
        Rule saved = repo.insert(rule);
        refresh();
        return saved;
    }

    public Rule update(long id, Rule rule) {
        if (!repo.update(id, rule)) {
            throw new NotFoundException("rule " + id);
        }
        refresh();
        return repo.findById(id).orElseThrow();
    }

    public void delete(long id) {
        if (!repo.delete(id)) {
            throw new NotFoundException("rule " + id);
        }
        refresh();
    }

    @Scheduled(fixedDelayString = "${herald.rules.refresh-ms:10000}", initialDelayString = "${herald.rules.refresh-ms:10000}")
    public void refresh() {
        byEventType = repo.findEnabled().stream().collect(Collectors.groupingBy(Rule::eventType));
    }
}
