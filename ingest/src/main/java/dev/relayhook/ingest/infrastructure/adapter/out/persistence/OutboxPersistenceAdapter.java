package dev.relayhook.ingest.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.relayhook.ingest.application.port.out.OutboxRepository;
import dev.relayhook.ingest.domain.model.OutboxMessage;

@Component
class OutboxPersistenceAdapter implements OutboxRepository {

    private final SpringDataOutboxRepository jpaRepository;

    OutboxPersistenceAdapter(SpringDataOutboxRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public OutboxMessage save(OutboxMessage message) {
        return toDomain(jpaRepository.save(toEntity(message)));
    }

    @Override
    @Transactional
    public List<OutboxMessage> findPending(int limit) {
        return jpaRepository.findPending(PageRequest.of(0, limit)).stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    private OutboxEntity toEntity(OutboxMessage m) {
        return new OutboxEntity(m.getId(), m.getEventId(), m.getCreatedAt());
    }

    private OutboxMessage toDomain(OutboxEntity e) {
        return OutboxMessage.restore(e.getId(), e.getEventId(), e.getCreatedAt());
    }
}
