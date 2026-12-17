package dev.relayhook.ingest.infrastructure.adapter.in.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import dev.relayhook.ingest.application.port.in.PublishPendingEventsUseCase;

@Component
class OutboxPoller {

    private final PublishPendingEventsUseCase publishPendingEvents;

    OutboxPoller(PublishPendingEventsUseCase publishPendingEvents) {
        this.publishPendingEvents = publishPendingEvents;
    }

    @Scheduled(fixedDelayString = "${ingest.outbox.poll-interval-ms:1000}")
    void poll() {
        publishPendingEvents.publishPending();
    }
}
