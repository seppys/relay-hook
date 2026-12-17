package dev.relayhook.ingest.application.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import dev.relayhook.ingest.application.port.in.AcceptEventUseCase;
import dev.relayhook.ingest.application.port.out.EventRepository;
import dev.relayhook.ingest.application.port.out.OutboxRepository;
import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.domain.model.OutboxMessage;

public class AcceptEventService implements AcceptEventUseCase {

    private final EventRepository eventRepository;
    private final OutboxRepository outboxRepository;

    public AcceptEventService(EventRepository eventRepository, OutboxRepository outboxRepository) {
        this.eventRepository = eventRepository;
        this.outboxRepository = outboxRepository;
    }

    @Override
    @Transactional
    public Event accept(UUID clientId, String type, String payload, String idempotencyKey) {
        Optional<Event> existing = eventRepository.findByClientIdAndIdempotencyKey(clientId, idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        Event event = eventRepository.save(Event.create(clientId, type, payload, idempotencyKey));
        outboxRepository.save(OutboxMessage.create(event.getId()));
        return event;
    }
}
