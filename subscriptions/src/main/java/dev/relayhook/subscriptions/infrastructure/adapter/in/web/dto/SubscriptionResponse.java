package dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto;

import java.util.Set;
import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public record SubscriptionResponse(UUID id, String clientId, String url, Set<String> eventTypes) {

    public static SubscriptionResponse from(Subscription s) {
        return new SubscriptionResponse(s.getId(), s.getClientId(), s.getUrl(), s.getEventTypes());
    }
}
