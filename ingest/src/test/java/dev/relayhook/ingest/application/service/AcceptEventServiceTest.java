package dev.relayhook.ingest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.domain.model.OutboxMessage;

class AcceptEventServiceTest {

    private static final String PAYLOAD = "{\"orderId\":42}";

    private InMemoryEventRepository eventRepository;
    private InMemoryOutboxRepository outboxRepository;
    private AcceptEventService service;

    @BeforeEach
    void setUp() {
        eventRepository = new InMemoryEventRepository();
        outboxRepository = new InMemoryOutboxRepository();
        service = new AcceptEventService(eventRepository, outboxRepository);
    }

    @Test
    void acceptSavesEventAndCreatesOutboxMessage() {
        Event event = service.accept(UUID.randomUUID(), "order.created", PAYLOAD, "key-1");

        assertThat(eventRepository.findById(event.getId())).isPresent();
        assertThat(outboxRepository.all()).hasSize(1);
        OutboxMessage message = outboxRepository.all().get(0);
        assertThat(message.getEventId()).isEqualTo(event.getId());
    }

    @Test
    void sameIdempotencyKeyReturnsOriginalEvent() {
        UUID clientId = UUID.randomUUID();
        Event first = service.accept(clientId, "order.created", PAYLOAD, "key-1");

        Event second = service.accept(clientId, "order.created", PAYLOAD, "key-1");

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(eventRepository.count()).isEqualTo(1);
        assertThat(outboxRepository.all()).hasSize(1);
    }

    @Test
    void sameKeyFromAnotherClientCreatesNewEvent() {
        service.accept(UUID.randomUUID(), "order.created", PAYLOAD, "key-1");
        service.accept(UUID.randomUUID(), "order.created", PAYLOAD, "key-1");

        assertThat(eventRepository.count()).isEqualTo(2);
    }

    @Test
    void acceptWithBlankTypeFails() {
        assertThatThrownBy(() -> service.accept(UUID.randomUUID(), " ", PAYLOAD, "key-1"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(eventRepository.count()).isZero();
        assertThat(outboxRepository.all()).isEmpty();
    }
}
