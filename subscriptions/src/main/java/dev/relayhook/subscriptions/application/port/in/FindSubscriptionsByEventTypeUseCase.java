package dev.relayhook.subscriptions.application.port.in;

import java.util.List;
import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface FindSubscriptionsByEventTypeUseCase {
    List<Subscription> findByEventType(UUID clientId, String eventType);
}
