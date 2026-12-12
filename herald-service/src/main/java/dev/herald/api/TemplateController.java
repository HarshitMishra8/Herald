package dev.herald.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.herald.api.dto.PublishTemplateRequest;
import dev.herald.common.Channel;
import dev.herald.common.NotFoundException;
import dev.herald.template.RenderedMessage;
import dev.herald.template.Template;
import dev.herald.template.TemplateService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/templates/{key}")
class TemplateController {

    private final TemplateService templates;

    TemplateController(TemplateService templates) {
        this.templates = templates;
    }

    @GetMapping
    List<Template> versions(@PathVariable String key) {
        return templates.versions(key);
    }

    @PostMapping("/{channel}/versions")
    @ResponseStatus(HttpStatus.CREATED)
    Template publish(@PathVariable String key, @PathVariable Channel channel,
                     @Valid @RequestBody PublishTemplateRequest req) {
        return templates.publish(key, channel, req.subject(), req.body(), req.activate(), req.author());
    }

    @PostMapping("/{channel}/versions/{version}/activate")
    Template activate(@PathVariable String key, @PathVariable Channel channel, @PathVariable int version) {
        return templates.activate(key, channel, version);
    }

    /** Render with sample data. Uses the active version unless ?version= is given. */
    @PostMapping("/{channel}/preview")
    RenderedMessage preview(@PathVariable String key, @PathVariable Channel channel,
                            @RequestParam(required = false) Integer version,
                            @RequestBody Map<String, Object> data) {
        Template t = (version == null ? templates.active(key, channel) : templates.version(key, channel, version))
                .orElseThrow(() -> new NotFoundException("template %s/%s".formatted(key, channel)));
        return templates.render(t, data);
    }
}
