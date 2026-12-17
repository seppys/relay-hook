package dev.relayhook.dispatcher.infrastructure.adapter.out.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.relayhook.dispatcher.application.port.out.DeliveryRepository;
import dev.relayhook.dispatcher.domain.model.Delivery;

@Component
class DeliveryPersistenceAdapter implements DeliveryRepository {

    private final SpringDataDeliveryRepository jpaRepository;

    DeliveryPersistenceAdapter(SpringDataDeliveryRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Delivery save(Delivery delivery) {
        return toDomain(jpaRepository.save(toEntity(delivery)));
    }

    @Override
    public Optional<Delivery> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public boolean exists(UUID eventId, UUID subscriptionId) {
        return jpaRepository.existsByEventIdAndSubscriptionId(eventId, subscriptionId);
    }

    @Override
    @Transactional
    public List<Delivery> findDue(Instant now, int limit) {
        return jpaRepository.findDue(now, PageRequest.of(0, limit)).stream().map(this::toDomain).toList();
    }

    private DeliveryEntity toEntity(Delivery d) {
        return new DeliveryEntity(d.getId(), d.getEventId(), d.getSubscriptionId(), d.getUrl(), d.getEventType(),
                d.getEventPayload(), d.getStatus(), d.getAttempts(), d.getNextAttemptAt());
    }

    private Delivery toDomain(DeliveryEntity e) {
        return Delivery.restore(e.getId(), e.getEventId(), e.getSubscriptionId(), e.getUrl(), e.getEventType(),
                e.getEventPayload(), e.getStatus(), e.getAttempts(), e.getNextAttemptAt());
    }
}
