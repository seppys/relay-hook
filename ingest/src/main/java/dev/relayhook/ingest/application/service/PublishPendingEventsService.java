package dev.relayhook.ingest.application.service;

import org.springframework.transaction.annotation.Transactional;

import dev.relayhook.ingest.application.port.in.PublishPendingEventsUseCase;
import dev.relayhook.ingest.application.port.out.EventPublishException;
import dev.relayhook.ingest.application.port.out.EventPublisher;
import dev.relayhook.ingest.application.port.out.EventRepository;
import dev.relayhook.ingest.application.port.out.OutboxRepository;
import dev.relayhook.ingest.domain.exception.EventNotFoundException;
import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.domain.model.OutboxMessage;

public class PublishPendingEventsService implements PublishPendingEventsUseCase {

    private final OutboxRepository outboxRepository;
    private final EventRepository eventRepository;
    private final EventPublisher eventPublisher;
    private final int batchSize;

    public PublishPendingEventsService(OutboxRepository outboxRepository, EventRepository eventRepository,
                                       EventPublisher eventPublisher, int batchSize) {
        this.outboxRepository = outboxRepository;
        this.eventRepository = eventRepository;
        this.eventPublisher = eventPublisher;
        this.batchSize = batchSize;
    }

    @Override
    @Transactional
    public int publishPending() {
        int published = 0;
        for (OutboxMessage message : outboxRepository.findPending(batchSize)) {
            Event event = eventRepository.findById(message.getEventId())
                    .orElseThrow(() -> new EventNotFoundException(message.getEventId()));
            try {
                eventPublisher.publish(event);
            } catch (EventPublishException e) {
                break;
            }
            outboxRepository.deleteById(message.getId());
            published++;
        }
        return published;
    }
}
