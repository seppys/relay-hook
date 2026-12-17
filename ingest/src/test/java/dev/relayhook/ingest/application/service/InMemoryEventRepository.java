package dev.relayhook.ingest.application.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import dev.relayhook.ingest.application.port.out.EventRepository;
import dev.relayhook.ingest.domain.model.Event;

class InMemoryEventRepository implements EventRepository {

    private final Map<UUID, Event> store = new HashMap<>();

    @Override
    public Event save(Event event) {
        store.put(event.getId(), event);
        return event;
    }

    @Override
    public Optional<Event> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Event> findByClientIdAndIdempotencyKey(UUID clientId, String idempotencyKey) {
        return store.values().stream()
                .filter(e -> e.getClientId().equals(clientId) && e.getIdempotencyKey().equals(idempotencyKey))
                .findFirst();
    }

    int count() {
        return store.size();
    }
}
