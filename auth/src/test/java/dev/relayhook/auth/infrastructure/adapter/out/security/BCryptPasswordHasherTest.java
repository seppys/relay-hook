package dev.relayhook.auth.infrastructure.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BCryptPasswordHasherTest {

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();

    @Test
    void hashIsNotThePassword() {
        assertThat(hasher.hash("secret-pass")).isNotEqualTo("secret-pass");
    }

    @Test
    void matchesTheOriginalPasswordOnly() {
        String hash = hasher.hash("secret-pass");

        assertThat(hasher.matches("secret-pass", hash)).isTrue();
        assertThat(hasher.matches("other-pass", hash)).isFalse();
    }

    @Test
    void samePasswordGivesDifferentHashes() {
        assertThat(hasher.hash("secret-pass")).isNotEqualTo(hasher.hash("secret-pass"));
    }
}
