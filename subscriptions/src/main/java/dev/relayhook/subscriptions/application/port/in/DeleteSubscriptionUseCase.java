package dev.relayhook.subscriptions.application.port.in;

import java.util.UUID;

public interface DeleteSubscriptionUseCase {
    void delete(UUID clientId, UUID id);
}
