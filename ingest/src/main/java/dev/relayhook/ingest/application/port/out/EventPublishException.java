package dev.relayhook.ingest.application.port.out;

import java.util.UUID;

public class EventPublishException extends RuntimeException {
    public EventPublishException(UUID eventId, Throwable cause) {
        super("Could not publish event " + eventId, cause);
    }
}
