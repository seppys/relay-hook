package dev.relayhook.dispatcher.domain.model;

import java.time.Instant;
import java.util.UUID;

public class Delivery {
    private final UUID id;
    private final UUID eventId;
    private final UUID subscriptionId;
    private final String url;
    private final String eventType;
    private final String eventPayload;
    private final DeliveryStatus status;
    private final int attempts;
    private final Instant nextAttemptAt;

    private Delivery(UUID id, UUID eventId, UUID subscriptionId, String url, String eventType, String eventPayload,
                     DeliveryStatus status, int attempts, Instant nextAttemptAt) {
        if (id == null) throw new IllegalArgumentException("id is required");
        if (eventId == null) throw new IllegalArgumentException("eventId is required");
        if (subscriptionId == null) throw new IllegalArgumentException("subscriptionId is required");
        if (url == null || url.isBlank()) throw new IllegalArgumentException("url is required");
        if (eventType == null || eventType.isBlank()) throw new IllegalArgumentException("eventType is required");
        if (eventPayload == null || eventPayload.isBlank()) throw new IllegalArgumentException("eventPayload is required");
        if (status == null) throw new IllegalArgumentException("status is required");
        if (attempts < 0) throw new IllegalArgumentException("attempts cannot be negative");
        if (status == DeliveryStatus.PENDING && nextAttemptAt == null) throw new IllegalArgumentException("nextAttemptAt is required");

        this.id = id;
        this.eventId = eventId;
        this.subscriptionId = subscriptionId;
        this.url = url;
        this.eventType = eventType;
        this.eventPayload = eventPayload;
        this.status = status;
        this.attempts = attempts;
        this.nextAttemptAt = nextAttemptAt;
    }

    public static Delivery create(UUID eventId, UUID subscriptionId, String url, String eventType, String eventPayload) {
        return new Delivery(UUID.randomUUID(), eventId, subscriptionId, url, eventType, eventPayload, DeliveryStatus.PENDING, 0, Instant.now());
    }

    public static Delivery restore(UUID id, UUID eventId, UUID subscriptionId, String url, String eventType, String eventPayload,
                                   DeliveryStatus status, int attempts, Instant nextAttemptAt) {
        return new Delivery(id, eventId, subscriptionId, url, eventType, eventPayload, status, attempts, nextAttemptAt);
    }

    public Delivery delivered() {
        return new Delivery(id, eventId, subscriptionId, url, eventType, eventPayload, DeliveryStatus.DELIVERED, attempts + 1, null);
    }

    public Delivery retryAt(Instant nextAttemptAt) {
        return new Delivery(id, eventId, subscriptionId, url, eventType, eventPayload, DeliveryStatus.PENDING, attempts + 1, nextAttemptAt);
    }

    public Delivery failed() {
        return new Delivery(id, eventId, subscriptionId, url, eventType, eventPayload, DeliveryStatus.FAILED, attempts + 1, null);
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public UUID getSubscriptionId() { return subscriptionId; }
    public String getUrl() { return url; }
    public String getEventType() { return eventType; }
    public String getEventPayload() { return eventPayload; }
    public DeliveryStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
}
