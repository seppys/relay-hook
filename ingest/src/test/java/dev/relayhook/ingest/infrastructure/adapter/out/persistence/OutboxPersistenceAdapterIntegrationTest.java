package dev.relayhook.ingest.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.domain.model.OutboxMessage;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({OutboxPersistenceAdapter.class, EventPersistenceAdapter.class})
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OutboxPersistenceAdapterIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private OutboxPersistenceAdapter outbox;

    @Autowired
    private EventPersistenceAdapter events;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate table ingest.event cascade");
    }

    private UUID savedEventId(String key) {
        return events.save(Event.create(UUID.randomUUID(), "order.created", "{}", key)).getId();
    }

    private OutboxMessage pendingMessage(String key, Instant createdAt) {
        return outbox.save(OutboxMessage.restore(UUID.randomUUID(), savedEventId(key), createdAt));
    }

    @Test
    void findPendingReturnsOldestFirst() {
        Instant now = Instant.now();
        OutboxMessage newest = pendingMessage("key-1", now);
        OutboxMessage oldest = pendingMessage("key-2", now.minusSeconds(60));

        List<OutboxMessage> pending = outbox.findPending(10);

        assertThat(pending).extracting(OutboxMessage::getId).containsExactly(oldest.getId(), newest.getId());
    }

    @Test
    void findPendingRespectsTheLimit() {
        pendingMessage("key-1", Instant.now());
        pendingMessage("key-2", Instant.now());
        pendingMessage("key-3", Instant.now());

        assertThat(outbox.findPending(2)).hasSize(2);
    }

    @Test
    void deletedMessagesAreNotReturned() {
        OutboxMessage message = pendingMessage("key-1", Instant.now());

        outbox.deleteById(message.getId());

        assertThat(outbox.findPending(10)).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from ingest.event", Integer.class)).isEqualTo(1);
    }

    @Test
    void deletingAMissingMessageDoesNotFail() {
        outbox.deleteById(UUID.randomUUID());
    }

    @Test
    void messagesLockedByAnotherTransactionAreSkipped() {
        pendingMessage("key-1", Instant.now());

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            List<OutboxMessage> locked = outbox.findPending(10);
            List<OutboxMessage> seenByOthers = CompletableFuture.supplyAsync(() -> outbox.findPending(10)).join();

            assertThat(locked).hasSize(1);
            assertThat(seenByOthers).isEmpty();
        });
    }
}
