package dev.relayhook.subscriptions.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SubscriptionTest {

    private static final UUID CLIENT_1 = UUID.randomUUID();

    @Test
    void createGeneratesId() {
        Subscription s = Subscription.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        assertThat(s.getId()).isNotNull();
        assertThat(s.getClientId()).isEqualTo(CLIENT_1);
        assertThat(s.getUrl()).isEqualTo("https://example.com/hook");
    }

    @Test
    void createFailsWithInvalidUrl() {
        assertThatThrownBy(() -> Subscription.create(CLIENT_1, "not-a-url", Set.of("order.created")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Subscription.create(CLIENT_1, "ftp://example.com", Set.of("order.created")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Subscription.create(CLIENT_1, null, Set.of("order.created")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createFailsWithoutEventTypes() {
        assertThatThrownBy(() -> Subscription.create(CLIENT_1, "https://example.com", Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createFailsWithoutClientId() {
        assertThatThrownBy(() -> Subscription.create(null, "https://example.com", Set.of("order.created")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void listensToOnlySubscribedTypes() {
        Subscription s = Subscription.create(CLIENT_1, "https://example.com", Set.of("order.created"));

        assertThat(s.listensTo("order.created")).isTrue();
        assertThat(s.listensTo("order.deleted")).isFalse();
    }

    @Test
    void changingOriginalSetDoesNotAffectSubscription() {
        Set<String> types = new HashSet<>(Set.of("order.created"));
        Subscription s = Subscription.create(CLIENT_1, "https://example.com", types);

        types.add("order.deleted");

        assertThat(s.listensTo("order.deleted")).isFalse();
    }

    @Test
    void createGeneratesASigningSecret() {
        Subscription s = Subscription.create(CLIENT_1, "https://example.com", Set.of("order.created"));

        assertThat(s.getSigningSecret()).hasSize(64).matches("[0-9a-f]+");
    }

    @Test
    void eachSubscriptionHasItsOwnSigningSecret() {
        Subscription first = Subscription.create(CLIENT_1, "https://example.com", Set.of("order.created"));
        Subscription second = Subscription.create(CLIENT_1, "https://example.com", Set.of("order.created"));

        assertThat(first.getSigningSecret()).isNotEqualTo(second.getSigningSecret());
    }

    @Test
    void restoreKeepsTheGivenSigningSecret() {
        Subscription s = Subscription.restore(UUID.randomUUID(), CLIENT_1, "https://example.com", Set.of("order.created"), "abc123");

        assertThat(s.getSigningSecret()).isEqualTo("abc123");
    }

    @Test
    void restoreFailsWithoutSigningSecret() {
        assertThatThrownBy(() -> Subscription.restore(UUID.randomUUID(), CLIENT_1, "https://example.com", Set.of("order.created"), " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
