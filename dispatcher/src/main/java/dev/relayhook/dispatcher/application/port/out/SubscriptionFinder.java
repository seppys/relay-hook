package dev.relayhook.dispatcher.application.port.out;

import java.util.List;
import java.util.UUID;

public interface SubscriptionFinder {
    List<SubscriptionTarget> findByEventType(UUID clientId, String eventType);
}
