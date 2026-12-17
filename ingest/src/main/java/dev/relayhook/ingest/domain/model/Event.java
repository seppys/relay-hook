package dev.relayhook.ingest.domain.model;

import java.time.Instant;
import java.util.UUID;

public class Event {
    private final UUID id;
    private final UUID clientId;
    private final String type;
    private final String payload;
    private final String idempotencyKey;
    private final Instant receivedAt;

    private Event(UUID id, UUID clientId, String type, String payload, String idempotencyKey, Instant receivedAt) {
        if (id == null) throw new IllegalArgumentException("id is required");
        if (clientId == null) throw new IllegalArgumentException("clientId is required");
        if (type == null || type.isBlank()) throw new IllegalArgumentException("type is required");
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new IllegalArgumentException("idempotencyKey is required");

        this.id = id;
        this.clientId = clientId;
        this.type = type;
        this.payload = payload;
        this.idempotencyKey = idempotencyKey;
        this.receivedAt = receivedAt;
    }

    public static Event create(UUID clientId, String type, String payload, String idempotencyKey) {
        return new Event(UUID.randomUUID(), clientId, type, payload, idempotencyKey, Instant.now());
    }

    public static Event restore(UUID id, UUID clientId, String type, String payload, String idempotencyKey, Instant receivedAt) {
        return new Event(id, clientId, type, payload, idempotencyKey, receivedAt);
    }

    public UUID getId() { return id; }
    public UUID getClientId() { return clientId; }
    public String getType() { return type; }
    public String getPayload() { return payload; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getReceivedAt() { return receivedAt; }
}
