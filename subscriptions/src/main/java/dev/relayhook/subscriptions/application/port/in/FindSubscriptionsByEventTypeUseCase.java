package dev.relayhook.subscriptions.application.port.in;

import java.util.List;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface FindSubscriptionsByEventTypeUseCase {
    List<Subscription> findByEventType(String clientId, String eventType);
}
