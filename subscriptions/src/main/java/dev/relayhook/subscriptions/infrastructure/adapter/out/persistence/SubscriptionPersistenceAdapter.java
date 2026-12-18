package dev.relayhook.subscriptions.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import dev.relayhook.subscriptions.application.port.out.SubscriptionRepository;
import dev.relayhook.subscriptions.domain.model.Subscription;

@Component
class SubscriptionPersistenceAdapter implements SubscriptionRepository {

    private final SpringDataSubscriptionRepository jpaRepository;

    SubscriptionPersistenceAdapter(SpringDataSubscriptionRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Subscription save(Subscription subscription) {
        SubscriptionEntity saved = jpaRepository.save(toEntity(subscription));
        return toDomain(saved);
    }

    @Override
    public Optional<Subscription> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Subscription> findByClientId(String clientId) {
        return jpaRepository.findByClientId(clientId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Subscription> findByClientIdAndEventType(String clientId, String eventType) {
        return jpaRepository.findByClientIdAndEventType(clientId, eventType).stream().map(this::toDomain).toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    private SubscriptionEntity toEntity(Subscription s) {
        return new SubscriptionEntity(s.getId(), s.getClientId(), s.getUrl(), s.getEventTypes(), s.getSigningSecret());
    }

    private Subscription toDomain(SubscriptionEntity e) {
        return Subscription.restore(e.getId(), e.getClientId(), e.getUrl(), e.getEventTypes(), e.getSigningSecret());
    }
}
