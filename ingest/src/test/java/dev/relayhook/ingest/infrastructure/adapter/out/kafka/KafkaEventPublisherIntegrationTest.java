package dev.relayhook.ingest.infrastructure.adapter.out.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import dev.relayhook.contracts.EventAccepted;
import dev.relayhook.ingest.application.port.out.EventPublishException;
import dev.relayhook.ingest.domain.model.Event;

@Testcontainers
class KafkaEventPublisherIntegrationTest {

    private static final String TOPIC = "events.accepted";

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.0");

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private KafkaTemplate<String, String> templateFor(String bootstrapServers, Map<String, Object> extra) {
        Map<String, Object> config = new java.util.HashMap<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.ACKS_CONFIG, "all"));
        config.putAll(extra);
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(config));
    }

    private ConsumerRecord<String, String> readOneRecord() {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(config)) {
            consumer.subscribe(List.of(TOPIC));
            long deadline = System.currentTimeMillis() + 15_000;
            while (System.currentTimeMillis() < deadline) {
                var records = consumer.poll(Duration.ofMillis(500));
                if (!records.isEmpty()) {
                    return records.iterator().next();
                }
            }
        }
        throw new AssertionError("no record received from " + TOPIC);
    }

    @Test
    void publishesTheEventToTheTopic() throws Exception {
        KafkaEventPublisher publisher = new KafkaEventPublisher(
                templateFor(kafka.getBootstrapServers(), Map.of()), objectMapper, TOPIC);
        Event event = Event.create(UUID.randomUUID(), "order.created", "{\"orderId\":42}", "key-1");

        publisher.publish(event);

        ConsumerRecord<String, String> record = readOneRecord();
        EventAccepted message = objectMapper.readValue(record.value(), EventAccepted.class);
        assertThat(record.key()).isEqualTo(event.getId().toString());
        assertThat(message.eventId()).isEqualTo(event.getId());
        assertThat(message.clientId()).isEqualTo(event.getClientId());
        assertThat(message.type()).isEqualTo("order.created");
        assertThat(message.payload()).isEqualTo("{\"orderId\":42}");
    }

    @Test
    void failsWhenTheBrokerIsUnreachable() {
        KafkaTemplate<String, String> template = templateFor("localhost:1", Map.of(
                ProducerConfig.MAX_BLOCK_MS_CONFIG, 1000,
                ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 1000,
                ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 2000));
        KafkaEventPublisher publisher = new KafkaEventPublisher(template, objectMapper, TOPIC);
        Event event = Event.create(UUID.randomUUID(), "order.created", "{}", "key-1");

        assertThatThrownBy(() -> publisher.publish(event)).isInstanceOf(EventPublishException.class);
    }
}
