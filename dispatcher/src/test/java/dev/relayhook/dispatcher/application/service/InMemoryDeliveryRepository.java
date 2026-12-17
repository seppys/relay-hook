package dev.relayhook.dispatcher.application.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import dev.relayhook.dispatcher.application.port.out.DeliveryRepository;
import dev.relayhook.dispatcher.domain.model.Delivery;
import dev.relayhook.dispatcher.domain.model.DeliveryStatus;

class InMemoryDeliveryRepository implements DeliveryRepository {

    private final Map<UUID, Delivery> store = new LinkedHashMap<>();

    @Override
    public Delivery save(Delivery delivery) {
        store.put(delivery.getId(), delivery);
        return delivery;
    }

    @Override
    public Optional<Delivery> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public boolean exists(UUID eventId, UUID subscriptionId) {
        return store.values().stream()
                .anyMatch(d -> d.getEventId().equals(eventId) && d.getSubscriptionId().equals(subscriptionId));
    }

    @Override
    public List<Delivery> findDue(Instant now, int limit) {
        return store.values().stream()
                .filter(d -> d.getStatus() == DeliveryStatus.PENDING && !d.getNextAttemptAt().isAfter(now))
                .sorted(Comparator.comparing(Delivery::getNextAttemptAt))
                .limit(limit)
                .toList();
    }

    List<Delivery> findAll() {
        return List.copyOf(store.values());
    }
}
