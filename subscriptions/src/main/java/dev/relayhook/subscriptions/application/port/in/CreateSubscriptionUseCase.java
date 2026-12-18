package dev.relayhook.subscriptions.application.port.in;

import java.util.Set;
import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface CreateSubscriptionUseCase {
    Subscription create(UUID clientId, String url, Set<String> eventTypes);
}
