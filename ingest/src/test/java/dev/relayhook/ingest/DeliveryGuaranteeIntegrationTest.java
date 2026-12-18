package dev.relayhook.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "ingest.outbox.poll-interval-ms=200",
                "spring.kafka.producer.properties.delivery.timeout.ms=3000",
                "spring.kafka.producer.properties.request.timeout.ms=2000",
                "spring.kafka.producer.properties.max.block.ms=2000"
        })
@Testcontainers
class DeliveryGuaranteeIntegrationTest {

    private static final String TOPIC = "events.accepted";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.0");

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate table ingest.event cascade");
    }

    private ResponseEntity<JsonNode> postEvent(String idempotencyKey) {
        return postEvent(idempotencyKey, UUID.randomUUID());
    }

    private ResponseEntity<JsonNode> postEvent(String idempotencyKey, UUID clientId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", idempotencyKey);
        headers.setBearerAuth(tokenFor(clientId));
        String body = "{\"type\":\"order.created\",\"payload\":{\"orderId\":42}}";
        return rest.postForEntity("/events", new HttpEntity<>(body, headers), JsonNode.class);
    }

    private String tokenFor(UUID clientId) {
        SecretKeySpec key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(clientId.toString())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    private List<ConsumerRecord<String, String>> recordsForKey(String key) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<ConsumerRecord<String, String>> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(config)) {
            consumer.subscribe(List.of(TOPIC));
            long deadline = System.currentTimeMillis() + 10_000;
            while (System.currentTimeMillis() < deadline && found.isEmpty()) {
                consumer.poll(Duration.ofMillis(500)).forEach(r -> {
                    if (key.equals(r.key())) {
                        found.add(r);
                    }
                });
            }
        }
        return found;
    }

    @Test
    void eventAcceptedWhileKafkaIsDownIsPublishedWhenItComesBack() {
        kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec();
        String eventId;
        try {
            ResponseEntity<JsonNode> response = postEvent("key-down");

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
            eventId = response.getBody().get("id").asText();
            await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(6)).untilAsserted(() ->
                    assertThat(count("select count(*) from ingest.outbox")).isEqualTo(1));
        } finally {
            kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec();
        }

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(count("select count(*) from ingest.outbox")).isZero());
        assertThat(recordsForKey(eventId)).isNotEmpty();
    }

    @Test
    void sameIdempotencyKeyDoesNotDuplicateTheEvent() {
        UUID clientId = UUID.randomUUID();
        kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec();
        try {
            ResponseEntity<JsonNode> first = postEvent("key-repeated", clientId);
            ResponseEntity<JsonNode> second = postEvent("key-repeated", clientId);

            assertThat(first.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
            assertThat(second.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
            assertThat(second.getBody().get("id")).isEqualTo(first.getBody().get("id"));
            assertThat(count("select count(*) from ingest.event")).isEqualTo(1);
            assertThat(count("select count(*) from ingest.outbox")).isEqualTo(1);
        } finally {
            kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec();
        }
    }

    @Test
    void acceptedEventEndsUpInTheTopic() {
        ResponseEntity<JsonNode> response = postEvent("key-ok");
        String eventId = response.getBody().get("id").asText();

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(count("select count(*) from ingest.outbox")).isZero());

        List<ConsumerRecord<String, String>> records = recordsForKey(eventId);
        assertThat(records).hasSize(1);
        assertThat(records.get(0).value()).contains("\"type\":\"order.created\"").contains("orderId");
    }
}
