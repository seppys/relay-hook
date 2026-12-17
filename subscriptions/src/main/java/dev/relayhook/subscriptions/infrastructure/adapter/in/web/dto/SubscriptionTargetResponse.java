package dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto;

import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public record SubscriptionTargetResponse(UUID id, String url) {

    public static SubscriptionTargetResponse from(Subscription s) {
        return new SubscriptionTargetResponse(s.getId(), s.getUrl());
    }
}
