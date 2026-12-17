package dev.relayhook.ingest.application.port.in;

import java.util.UUID;

import dev.relayhook.ingest.domain.model.Event;

public interface AcceptEventUseCase {
    Event accept(UUID clientId, String type, String payload, String idempotencyKey);
}
