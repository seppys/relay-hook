package dev.relayhook.ingest.application.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.relayhook.ingest.application.port.out.OutboxRepository;
import dev.relayhook.ingest.domain.model.OutboxMessage;

class InMemoryOutboxRepository implements OutboxRepository {

    private final Map<UUID, OutboxMessage> store = new HashMap<>();

    @Override
    public OutboxMessage save(OutboxMessage message) {
        store.put(message.getId(), message);
        return message;
    }

    @Override
    public List<OutboxMessage> findPending(int limit) {
        return store.values().stream()
                .sorted(Comparator.comparing(OutboxMessage::getCreatedAt))
                .limit(limit)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        store.remove(id);
    }

    List<OutboxMessage> all() {
        return List.copyOf(store.values());
    }
}
