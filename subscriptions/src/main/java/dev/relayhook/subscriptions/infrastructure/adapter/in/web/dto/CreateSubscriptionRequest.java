package dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto;

import java.util.Set;

public record CreateSubscriptionRequest(String url, Set<String> eventTypes) {
}
