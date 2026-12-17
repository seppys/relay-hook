package dev.relayhook.dispatcher.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.relayhook.dispatcher.domain.model.Delivery;

public interface DeliveryRepository {
    Delivery save(Delivery delivery);
    Optional<Delivery> findById(UUID id);
    boolean exists(UUID eventId, UUID subscriptionId);
    List<Delivery> findDue(Instant now, int limit);
}
