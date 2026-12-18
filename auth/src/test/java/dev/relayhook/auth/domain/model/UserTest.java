package dev.relayhook.auth.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void createGeneratesIdAndKeepsPasswordHash() {
        User user = User.create("ana@example.com", "hash");

        assertThat(user.getId()).isNotNull();
        assertThat(user.getPasswordHash()).isEqualTo("hash");
        assertThat(user.getCreatedAt()).isNotNull();
    }

    @Test
    void emailIsNormalized() {
        User user = User.create("  Ana@Example.COM ", "hash");

        assertThat(user.getEmail()).isEqualTo("ana@example.com");
    }

    @Test
    void createFailsWithInvalidEmail() {
        assertThatThrownBy(() -> User.create("not-an-email", "hash"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email must be valid");
    }

    @Test
    void createFailsWithoutEmail() {
        assertThatThrownBy(() -> User.create(null, "hash"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createFailsWithBlankPasswordHash() {
        assertThatThrownBy(() -> User.create("ana@example.com", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("passwordHash is required");
    }

    @Test
    void restoreKeepsAllFields() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.now();

        User user = User.restore(id, "ana@example.com", "hash", createdAt);

        assertThat(user.getId()).isEqualTo(id);
        assertThat(user.getCreatedAt()).isEqualTo(createdAt);
    }
}
