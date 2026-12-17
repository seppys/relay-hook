package dev.relayhook.ingest.application.port.out;

import dev.relayhook.ingest.domain.model.Event;

public interface EventPublisher {
    /**
     * Publishes the event and returns only once the broker has confirmed it.
     *
     * @throws EventPublishException if the event could not be published
     */
    void publish(Event event);
}
