package dev.relayhook.dispatcher.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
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

import dev.relayhook.dispatcher.domain.model.Delivery;
import dev.relayhook.dispatcher.domain.model.DeliveryStatus;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(DeliveryPersistenceAdapter.class)
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DeliveryPersistenceAdapterIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private DeliveryPersistenceAdapter adapter;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate table dispatcher.delivery");
    }

    private Delivery delivery(DeliveryStatus status, Instant nextAttemptAt) {
        return adapter.save(Delivery.restore(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "https://example.com/hook", "order.created", "{\"a\":1}", status, 0, nextAttemptAt));
    }

    @Test
    void savesAndFindsById() {
        Delivery saved = delivery(DeliveryStatus.PENDING, Instant.now());

        Delivery found = adapter.findById(saved.getId()).orElseThrow();

        assertThat(found.getEventId()).isEqualTo(saved.getEventId());
        assertThat(found.getSubscriptionId()).isEqualTo(saved.getSubscriptionId());
        assertThat(found.getUrl()).isEqualTo("https://example.com/hook");
        assertThat(found.getEventPayload()).isEqualTo("{\"a\":1}");
        assertThat(found.getStatus()).isEqualTo(DeliveryStatus.PENDING);
    }

    @Test
    void savingAgainUpdatesTheDelivery() {
        Delivery saved = delivery(DeliveryStatus.PENDING, Instant.now());

        adapter.save(saved.delivered());

        Delivery found = adapter.findById(saved.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(found.getAttempts()).isEqualTo(1);
        assertThat(found.getNextAttemptAt()).isNull();
    }

    @Test
    void findDueReturnsOnlyPendingDeliveriesWhoseTimeHasCome() {
        Instant now = Instant.now();
        Delivery due = delivery(DeliveryStatus.PENDING, now.minusSeconds(10));
        delivery(DeliveryStatus.PENDING, now.plusSeconds(60));
        delivery(DeliveryStatus.DELIVERED, null);
        delivery(DeliveryStatus.FAILED, null);

        assertThat(adapter.findDue(now, 10)).extracting(Delivery::getId).containsExactly(due.getId());
    }

    @Test
    void findDueReturnsOldestFirstAndRespectsLimit() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Delivery newest = delivery(DeliveryStatus.PENDING, now.minusSeconds(1));
        Delivery oldest = delivery(DeliveryStatus.PENDING, now.minusSeconds(60));
        delivery(DeliveryStatus.PENDING, now.minusSeconds(30));

        assertThat(adapter.findDue(now, 2)).extracting(Delivery::getId)
                .startsWith(oldest.getId())
                .doesNotContain(newest.getId());
    }

    @Test
    void existsChecksEventAndSubscription() {
        Delivery saved = delivery(DeliveryStatus.PENDING, Instant.now());

        assertThat(adapter.exists(saved.getEventId(), saved.getSubscriptionId())).isTrue();
        assertThat(adapter.exists(saved.getEventId(), UUID.randomUUID())).isFalse();
    }

    @Test
    void rejectsTwoDeliveriesForTheSameEventAndSubscription() {
        Delivery saved = delivery(DeliveryStatus.PENDING, Instant.now());

        assertThatThrownBy(() -> adapter.save(Delivery.create(saved.getEventId(), saved.getSubscriptionId(),
                "https://example.com/hook", "order.created", "{}")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
