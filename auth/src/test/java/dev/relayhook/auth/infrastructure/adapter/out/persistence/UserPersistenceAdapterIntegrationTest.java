package dev.relayhook.auth.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

import dev.relayhook.auth.domain.model.User;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(UserPersistenceAdapter.class)
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class UserPersistenceAdapterIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private UserPersistenceAdapter adapter;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("truncate table auth.users");
    }

    @Test
    void savesAndFindsByEmail() {
        User saved = adapter.save(User.create("ana@example.com", "hash"));

        User found = adapter.findByEmail("ana@example.com").orElseThrow();

        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getPasswordHash()).isEqualTo("hash");
    }

    @Test
    void findByEmailIgnoresCase() {
        adapter.save(User.create("ana@example.com", "hash"));

        assertThat(adapter.findByEmail("ANA@Example.com")).isPresent();
    }

    @Test
    void findByEmailReturnsEmptyWhenMissing() {
        assertThat(adapter.findByEmail("nobody@example.com")).isEmpty();
    }

    @Test
    void rejectsDuplicatedEmails() {
        adapter.save(User.create("ana@example.com", "hash"));

        assertThatThrownBy(() -> adapter.save(User.create("ana@example.com", "other")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
