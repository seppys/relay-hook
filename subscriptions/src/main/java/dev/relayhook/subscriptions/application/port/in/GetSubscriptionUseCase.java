package dev.relayhook.subscriptions.application.port.in;

import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface GetSubscriptionUseCase {
    Subscription getById(UUID clientId, UUID id);
}
