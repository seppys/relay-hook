package dev.relayhook.ingest.infrastructure.adapter.in.web;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import dev.relayhook.ingest.application.port.in.AcceptEventUseCase;
import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.infrastructure.adapter.in.web.dto.CreateEventRequest;
import dev.relayhook.ingest.infrastructure.adapter.in.web.dto.EventResponse;

@RestController
@RequestMapping("/events")
class EventController {

    private static final int MAX_PAYLOAD_BYTES = 256 * 1024;

    private final AcceptEventUseCase acceptEvent;

    EventController(AcceptEventUseCase acceptEvent) {
        this.acceptEvent = acceptEvent;
    }

    @PostMapping
    ResponseEntity<EventResponse> accept(@AuthenticationPrincipal Jwt jwt,
                                         @RequestHeader("Idempotency-Key") String idempotencyKey,
                                         @RequestBody CreateEventRequest request) {
        if (request.payload() == null || request.payload().isNull()) {
            throw new IllegalArgumentException("payload is required");
        }
        String payload = request.payload().toString();
        if (payload.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(413), "payload is too large");
        }

        Event event = acceptEvent.accept(UUID.fromString(jwt.getSubject()), request.type(), payload, idempotencyKey);
        return ResponseEntity.accepted().body(EventResponse.from(event));
    }
}
