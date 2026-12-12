package dev.herald.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.herald.api.dto.RuleRequest;
import dev.herald.common.NotFoundException;
import dev.herald.routing.Rule;
import dev.herald.routing.RuleService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/rules")
class RuleController {

    private final RuleService rules;

    RuleController(RuleService rules) {
        this.rules = rules;
    }

    @GetMapping
    List<Rule> list() {
        return rules.all();
    }

    @GetMapping("/{id}")
    Rule get(@PathVariable long id) {
        return rules.get(id).orElseThrow(() -> new NotFoundException("rule " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Rule create(@Valid @RequestBody RuleRequest req) {
        return rules.create(req.toRule());
    }

    @PutMapping("/{id}")
    Rule update(@PathVariable long id, @Valid @RequestBody RuleRequest req) {
        return rules.update(id, req.toRule());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        rules.delete(id);
    }
}
