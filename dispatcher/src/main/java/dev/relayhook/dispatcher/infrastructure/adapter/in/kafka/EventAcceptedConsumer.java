package dev.relayhook.dispatcher.infrastructure.adapter.in.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import dev.relayhook.contracts.EventAccepted;
import dev.relayhook.dispatcher.application.port.in.CreateDeliveryUseCase;

@Component
class EventAcceptedConsumer {

    private final CreateDeliveryUseCase createDelivery;
    private final ObjectMapper objectMapper;

    EventAcceptedConsumer(CreateDeliveryUseCase createDelivery, ObjectMapper objectMapper) {
        this.createDelivery = createDelivery;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${dispatcher.kafka.events-topic}")
    void onMessage(String message) throws JsonProcessingException {
        EventAccepted event = objectMapper.readValue(message, EventAccepted.class);
        createDelivery.create(event.eventId(), event.clientId(), event.type(), event.payload());
    }
}
