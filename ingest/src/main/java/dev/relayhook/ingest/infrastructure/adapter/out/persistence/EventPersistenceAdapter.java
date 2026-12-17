package dev.relayhook.ingest.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import dev.relayhook.ingest.application.port.out.EventRepository;
import dev.relayhook.ingest.domain.model.Event;

@Component
class EventPersistenceAdapter implements EventRepository {

    private final SpringDataEventRepository jpaRepository;

    EventPersistenceAdapter(SpringDataEventRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Event save(Event event) {
        return toDomain(jpaRepository.save(toEntity(event)));
    }

    @Override
    public Optional<Event> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Event> findByClientIdAndIdempotencyKey(UUID clientId, String idempotencyKey) {
        return jpaRepository.findByClientIdAndIdempotencyKey(clientId, idempotencyKey).map(this::toDomain);
    }

    private EventEntity toEntity(Event e) {
        return new EventEntity(e.getId(), e.getClientId(), e.getType(), e.getPayload(), e.getIdempotencyKey(), e.getReceivedAt());
    }

    private Event toDomain(EventEntity e) {
        return Event.restore(e.getId(), e.getClientId(), e.getType(), e.getPayload(), e.getIdempotencyKey(), e.getReceivedAt());
    }
}
