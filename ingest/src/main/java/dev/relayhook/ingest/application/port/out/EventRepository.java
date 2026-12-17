package dev.relayhook.ingest.application.port.out;

import java.util.Optional;
import java.util.UUID;

import dev.relayhook.ingest.domain.model.Event;

public interface EventRepository {
    Event save(Event event);
    Optional<Event> findById(UUID id);
    Optional<Event> findByClientIdAndIdempotencyKey(UUID clientId, String idempotencyKey);
}
