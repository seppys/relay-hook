package dev.relayhook.ingest.domain.model;

import java.time.Instant;
import java.util.UUID;

public class OutboxMessage {
    private final UUID id;
    private final UUID eventId;
    private final Instant createdAt;

    private OutboxMessage(UUID id, UUID eventId, Instant createdAt) {
        if (id == null) throw new IllegalArgumentException("id is required");
        if (eventId == null) throw new IllegalArgumentException("eventId is required");
        if (createdAt == null) throw new IllegalArgumentException("createdAt is required");

        this.id = id;
        this.eventId = eventId;
        this.createdAt = createdAt;
    }

    public static OutboxMessage create(UUID eventId) {
        return new OutboxMessage(UUID.randomUUID(), eventId, Instant.now());
    }

    public static OutboxMessage restore(UUID id, UUID eventId, Instant createdAt) {
        return new OutboxMessage(id, eventId, createdAt);
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public Instant getCreatedAt() { return createdAt; }
}
