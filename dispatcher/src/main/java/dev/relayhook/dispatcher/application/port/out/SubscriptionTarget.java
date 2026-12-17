package dev.relayhook.dispatcher.application.port.out;

import java.util.UUID;

public record SubscriptionTarget(UUID id, String url) {
}
