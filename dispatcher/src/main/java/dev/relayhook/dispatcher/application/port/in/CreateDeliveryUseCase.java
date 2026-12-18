package dev.relayhook.dispatcher.application.port.in;

import java.util.UUID;

public interface CreateDeliveryUseCase {
    void create(UUID eventId, UUID clientId, String eventType, String eventPayload);
}
