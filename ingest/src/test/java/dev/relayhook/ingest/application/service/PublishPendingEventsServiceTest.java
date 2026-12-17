package dev.relayhook.ingest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.ingest.domain.exception.EventNotFoundException;
import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.domain.model.OutboxMessage;

class PublishPendingEventsServiceTest {

    private InMemoryEventRepository eventRepository;
    private InMemoryOutboxRepository outboxRepository;
    private FakeEventPublisher publisher;
    private PublishPendingEventsService service;

    @BeforeEach
    void setUp() {
        eventRepository = new InMemoryEventRepository();
        outboxRepository = new InMemoryOutboxRepository();
        publisher = new FakeEventPublisher();
        service = new PublishPendingEventsService(outboxRepository, eventRepository, publisher, 10);
    }

    private Event acceptedEvent(String key) {
        Event event = eventRepository.save(Event.create(UUID.randomUUID(), "order.created", "{}", key));
        outboxRepository.save(OutboxMessage.create(event.getId()));
        return event;
    }

    @Test
    void publishesPendingEventsAndRemovesThemFromTheOutbox() {
        Event first = acceptedEvent("key-1");
        Event second = acceptedEvent("key-2");

        int published = service.publishPending();

        assertThat(published).isEqualTo(2);
        assertThat(publisher.published()).extracting(Event::getId).containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(outboxRepository.all()).isEmpty();
    }

    @Test
    void messageStaysPendingWhenPublisherFails() {
        Event event = acceptedEvent("key-1");
        publisher.failFor(event.getId());

        int published = service.publishPending();

        assertThat(published).isZero();
        assertThat(outboxRepository.findPending(10)).hasSize(1);
    }

    @Test
    void failedMessageIsPublishedOnNextRun() {
        Event event = acceptedEvent("key-1");
        FakeEventPublisher failing = new FakeEventPublisher();
        failing.failFor(event.getId());
        new PublishPendingEventsService(outboxRepository, eventRepository, failing, 10).publishPending();

        int published = service.publishPending();

        assertThat(published).isEqualTo(1);
        assertThat(outboxRepository.findPending(10)).isEmpty();
    }

    @Test
    void doesNotPublishTheSameEventTwice() {
        acceptedEvent("key-1");
        service.publishPending();

        int published = service.publishPending();

        assertThat(published).isZero();
        assertThat(publisher.published()).hasSize(1);
    }

    @Test
    void respectsBatchSize() {
        acceptedEvent("key-1");
        acceptedEvent("key-2");
        acceptedEvent("key-3");
        PublishPendingEventsService smallBatch = new PublishPendingEventsService(outboxRepository, eventRepository, publisher, 2);

        int published = smallBatch.publishPending();

        assertThat(published).isEqualTo(2);
        assertThat(outboxRepository.findPending(10)).hasSize(1);
    }

    @Test
    void failsWhenTheEventOfAMessageDoesNotExist() {
        outboxRepository.save(OutboxMessage.create(UUID.randomUUID()));

        assertThatThrownBy(() -> service.publishPending()).isInstanceOf(EventNotFoundException.class);
    }
}
