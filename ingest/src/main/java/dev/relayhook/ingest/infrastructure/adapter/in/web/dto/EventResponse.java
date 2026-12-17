package dev.relayhook.ingest.infrastructure.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

import dev.relayhook.ingest.domain.model.Event;

public record EventResponse(UUID id, UUID clientId, String type, Instant receivedAt) {

    public static EventResponse from(Event e) {
        return new EventResponse(e.getId(), e.getClientId(), e.getType(), e.getReceivedAt());
    }
}
