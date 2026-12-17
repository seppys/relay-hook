package dev.relayhook.contracts;

import java.time.Instant;
import java.util.UUID;

public record EventAccepted(UUID eventId, UUID clientId, String type, String payload, Instant receivedAt) {
}
