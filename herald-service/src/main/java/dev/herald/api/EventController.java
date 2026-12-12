package dev.herald.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.herald.api.dto.PublishEventRequest;
import dev.herald.ingest.IngestService;
import dev.herald.ingest.IngestService.IngestResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/v1/events")
class EventController {

    private final IngestService ingest;

    EventController(IngestService ingest) {
        this.ingest = ingest;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    IngestResult publish(@Valid @RequestBody PublishEventRequest req) {
        return ingest.publish(req);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.ACCEPTED)
    List<IngestResult> publishBatch(@RequestBody @NotEmpty @Size(max = 1000) List<@Valid PublishEventRequest> reqs) {
        return ingest.publishAll(reqs);
    }
}
