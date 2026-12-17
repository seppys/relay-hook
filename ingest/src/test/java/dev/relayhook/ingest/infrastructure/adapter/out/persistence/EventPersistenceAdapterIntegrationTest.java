package dev.relayhook.ingest.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import dev.relayhook.ingest.domain.model.Event;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(EventPersistenceAdapter.class)
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class EventPersistenceAdapterIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private EventPersistenceAdapter adapter;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate table ingest.event cascade");
    }

    @Test
    void saveAndFindById() {
        Event saved = adapter.save(Event.create(UUID.randomUUID(), "order.created", "{\"orderId\":42}", "key-1"));

        Event found = adapter.findById(saved.getId()).orElseThrow();

        assertThat(found.getClientId()).isEqualTo(saved.getClientId());
        assertThat(found.getType()).isEqualTo("order.created");
        assertThat(found.getPayload()).isEqualTo("{\"orderId\":42}");
        assertThat(found.getIdempotencyKey()).isEqualTo("key-1");
        assertThat(found.getReceivedAt()).isCloseTo(saved.getReceivedAt(), within(1, ChronoUnit.MILLIS));
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        assertThat(adapter.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void findByClientIdAndIdempotencyKeyReturnsTheEvent() {
        UUID clientId = UUID.randomUUID();
        Event saved = adapter.save(Event.create(clientId, "order.created", "{}", "key-1"));

        assertThat(adapter.findByClientIdAndIdempotencyKey(clientId, "key-1")).get()
                .extracting(Event::getId).isEqualTo(saved.getId());
    }

    @Test
    void sameKeyFromAnotherClientIsNotFound() {
        adapter.save(Event.create(UUID.randomUUID(), "order.created", "{}", "key-1"));

        assertThat(adapter.findByClientIdAndIdempotencyKey(UUID.randomUUID(), "key-1")).isEmpty();
    }

    @Test
    void sameKeyForTheSameClientIsRejected() {
        UUID clientId = UUID.randomUUID();
        adapter.save(Event.create(clientId, "order.created", "{}", "key-1"));

        assertThatThrownBy(() -> adapter.save(Event.create(clientId, "order.paid", "{}", "key-1")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
