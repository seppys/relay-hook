package dev.relayhook.ingest.infrastructure.adapter.out.kafka;

import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import dev.relayhook.contracts.EventAccepted;
import dev.relayhook.ingest.application.port.out.EventPublishException;
import dev.relayhook.ingest.application.port.out.EventPublisher;
import dev.relayhook.ingest.domain.model.Event;

@Component
class KafkaEventPublisher implements EventPublisher {

    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    KafkaEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                        ObjectMapper objectMapper,
                        @Value("${ingest.kafka.events-topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Override
    public void publish(Event event) {
        try {
            String message = objectMapper.writeValueAsString(toMessage(event));
            kafkaTemplate.send(topic, event.getId().toString(), message).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EventPublishException(event.getId(), e);
        } catch (Exception e) {
            throw new EventPublishException(event.getId(), e);
        }
    }

    private EventAccepted toMessage(Event e) {
        return new EventAccepted(e.getId(), e.getClientId(), e.getType(), e.getPayload(), e.getReceivedAt());
    }
}
