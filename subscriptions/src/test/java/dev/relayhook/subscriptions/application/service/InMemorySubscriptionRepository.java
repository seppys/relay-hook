package dev.relayhook.subscriptions.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import dev.relayhook.subscriptions.application.port.out.SubscriptionRepository;
import dev.relayhook.subscriptions.domain.model.Subscription;

class InMemorySubscriptionRepository implements SubscriptionRepository {

    private final Map<UUID, Subscription> store = new HashMap<>();

    @Override
    public Subscription save(Subscription subscription) {
        store.put(subscription.getId(), subscription);
        return subscription;
    }

    @Override
    public Optional<Subscription> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Subscription> findByClientId(String clientId) {
        return store.values().stream()
                .filter(s -> s.getClientId().equals(clientId))
                .toList();
    }

    @Override
    public List<Subscription> findByClientIdAndEventType(String clientId, String eventType) {
        return store.values().stream()
                .filter(s -> s.getClientId().equals(clientId) && s.listensTo(eventType))
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        store.remove(id);
    }
}
