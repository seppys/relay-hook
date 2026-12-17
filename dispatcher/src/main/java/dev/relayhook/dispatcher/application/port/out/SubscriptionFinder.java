package dev.relayhook.dispatcher.application.port.out;

import java.util.List;

public interface SubscriptionFinder {
    List<SubscriptionTarget> findByEventType(String eventType);
}
