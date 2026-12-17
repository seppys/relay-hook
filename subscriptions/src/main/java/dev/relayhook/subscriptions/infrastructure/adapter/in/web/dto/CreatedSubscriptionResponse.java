package dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto;

import java.util.Set;
import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public record CreatedSubscriptionResponse(UUID id, String clientId, String url, Set<String> eventTypes, String signingSecret) {

    public static CreatedSubscriptionResponse from(Subscription s) {
        return new CreatedSubscriptionResponse(s.getId(), s.getClientId(), s.getUrl(), s.getEventTypes(), s.getSigningSecret());
    }
}
