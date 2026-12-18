package dev.relayhook.subscriptions.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface SubscriptionRepository {
    Subscription save(Subscription subscription);
    Optional<Subscription> findById(UUID id);
    List<Subscription> findByClientId(String clientId);
    List<Subscription> findByClientIdAndEventType(String clientId, String eventType);
    void deleteById(UUID id);
}
