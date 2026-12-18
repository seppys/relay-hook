package dev.relayhook.subscriptions.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import dev.relayhook.subscriptions.domain.model.Subscription;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SubscriptionPersistenceAdapter.class)
@Testcontainers
// no wrapping transaction: each adapter call commits, so we really hit the database
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SubscriptionPersistenceAdapterIntegrationTest {

    private static final UUID CLIENT_1 = UUID.randomUUID();
    private static final UUID CLIENT_2 = UUID.randomUUID();
    private static final UUID CLIENT_3 = UUID.randomUUID();

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private SubscriptionPersistenceAdapter adapter;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate table subscriptions.subscription cascade");
    }

    @Test
    void saveAndFindById() {
        Subscription saved = adapter.save(
                Subscription.create(CLIENT_1, "https://example.com/hook", Set.of("order.created", "order.paid")));

        Subscription found = adapter.findById(saved.getId()).orElseThrow();

        assertThat(found.getClientId()).isEqualTo(CLIENT_1);
        assertThat(found.getUrl()).isEqualTo("https://example.com/hook");
        assertThat(found.getEventTypes()).containsExactlyInAnyOrder("order.created", "order.paid");
        assertThat(found.getSigningSecret()).isEqualTo(saved.getSigningSecret());
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        assertThat(adapter.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void findByClientIdReturnsOnlyThatClient() {
        adapter.save(Subscription.create(CLIENT_1, "https://example.com/a", Set.of("order.created")));
        adapter.save(Subscription.create(CLIENT_1, "https://example.com/b", Set.of("order.created")));
        adapter.save(Subscription.create(CLIENT_2, "https://example.com/c", Set.of("order.created")));

        List<Subscription> result = adapter.findByClientId(CLIENT_1);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(s -> s.getClientId().equals(CLIENT_1));
    }

    @Test
    void findByClientIdAndEventTypeReturnsOnlySubscribedOnesOfTheClient() {
        adapter.save(Subscription.create(CLIENT_1, "https://example.com/a", Set.of("order.created", "order.paid")));
        adapter.save(Subscription.create(CLIENT_2, "https://example.com/b", Set.of("order.paid")));
        adapter.save(Subscription.create(CLIENT_3, "https://example.com/c", Set.of("user.created")));

        List<Subscription> result = adapter.findByClientIdAndEventType(CLIENT_1, "order.paid");

        assertThat(result).hasSize(1);
        assertThat(result).extracting(Subscription::getClientId).containsExactly(CLIENT_1);
    }

    @Test
    void deleteRemovesSubscriptionAndItsEventTypes() {
        Subscription saved = adapter.save(
                Subscription.create(CLIENT_1, "https://example.com/hook", Set.of("order.created", "order.paid")));

        adapter.deleteById(saved.getId());

        assertThat(adapter.findById(saved.getId())).isEmpty();
        Integer leftovers = jdbc.queryForObject("select count(*) from subscriptions.subscription_event_type", Integer.class);
        assertThat(leftovers).isZero();
    }

    @Test
    void deleteMissingIdDoesNotFail() {
        adapter.deleteById(UUID.randomUUID());
    }
}
