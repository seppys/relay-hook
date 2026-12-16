package dev.relayhook.subscriptions.application.port.in;

import java.util.Set;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface CreateSubscriptionUseCase {
    Subscription create(String clientId, String url, Set<String> eventTypes);
}
