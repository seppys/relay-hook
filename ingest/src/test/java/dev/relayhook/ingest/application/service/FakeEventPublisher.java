package dev.relayhook.ingest.application.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.relayhook.ingest.application.port.out.EventPublishException;
import dev.relayhook.ingest.application.port.out.EventPublisher;
import dev.relayhook.ingest.domain.model.Event;

class FakeEventPublisher implements EventPublisher {

    private final List<Event> published = new ArrayList<>();
    private final Set<UUID> failingEventIds = new HashSet<>();

    @Override
    public void publish(Event event) {
        if (failingEventIds.contains(event.getId())) {
            throw new EventPublishException(event.getId(), new RuntimeException("broker unavailable"));
        }
        published.add(event);
    }

    void failFor(UUID eventId) {
        failingEventIds.add(eventId);
    }

    List<Event> published() {
        return published;
    }
}
