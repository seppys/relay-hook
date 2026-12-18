package dev.relayhook.dispatcher.infrastructure.adapter.in.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import dev.relayhook.contracts.EventAccepted;

class EventAcceptedConsumerTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final List<String> received = new ArrayList<>();
    private final EventAcceptedConsumer consumer = new EventAcceptedConsumer(
            (eventId, clientId, eventType, eventPayload) -> received.add(eventId + "|" + clientId + "|" + eventType + "|" + eventPayload),
            objectMapper);

    @Test
    void passesTheEventToTheUseCase() throws Exception {
        EventAccepted event = new EventAccepted(UUID.randomUUID(), UUID.randomUUID(), "order.created", "{\"a\":1}", Instant.now());

        consumer.onMessage(objectMapper.writeValueAsString(event));

        assertThat(received).containsExactly(event.eventId() + "|" + event.clientId() + "|order.created|{\"a\":1}");
    }

    @Test
    void rejectsMalformedMessages() {
        assertThatThrownBy(() -> consumer.onMessage("not json"))
                .isInstanceOf(JsonProcessingException.class);
        assertThat(received).isEmpty();
    }
}
