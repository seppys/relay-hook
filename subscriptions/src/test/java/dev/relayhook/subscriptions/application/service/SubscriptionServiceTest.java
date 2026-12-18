package dev.relayhook.subscriptions.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;

class SubscriptionServiceTest {

    private static final UUID CLIENT_1 = UUID.randomUUID();
    private static final UUID CLIENT_2 = UUID.randomUUID();

    private InMemorySubscriptionRepository repository;
    private SubscriptionService service;

    @BeforeEach
    void setUp() {
        repository = new InMemorySubscriptionRepository();
        service = new SubscriptionService(repository);
    }

    @Test
    void createSavesSubscription() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        assertThat(repository.findById(created.getId())).isPresent();
    }

    @Test
    void createWithInvalidUrlFails() {
        assertThatThrownBy(() -> service.create(CLIENT_1, "nope", Set.of("order.created")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getByIdReturnsSubscription() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        Subscription found = service.getById(CLIENT_1, created.getId());

        assertThat(found.getId()).isEqualTo(created.getId());
    }

    @Test
    void findByEventTypeReturnsOnlyMatchingSubscriptionsOfTheClient() {
        Subscription orders = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));
        service.create(CLIENT_1, "https://example.com/users", Set.of("user.created"));
        service.create(CLIENT_2, "https://example.com/other", Set.of("order.created"));

        List<Subscription> found = service.findByEventType(CLIENT_1, "order.created");

        assertThat(found).extracting(Subscription::getId).containsExactly(orders.getId());
    }

    @Test
    void getByIdFailsWhenNotFound() {
        assertThatThrownBy(() -> service.getById(CLIENT_1, UUID.randomUUID()))
                .isInstanceOf(SubscriptionNotFoundException.class);
    }

    @Test
    void deleteRemovesSubscription() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        service.delete(CLIENT_1, created.getId());

        assertThat(repository.findById(created.getId())).isEmpty();
    }

    @Test
    void deleteTwiceDoesNotFail() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));
        service.delete(CLIENT_1, created.getId());

        assertThatCode(() -> service.delete(CLIENT_1, created.getId())).doesNotThrowAnyException();
    }

    @Test
    void listByClientReturnsOnlyThatClientsSubscriptions() {
        service.create(CLIENT_1, "https://example.com/a", Set.of("order.created"));
        service.create(CLIENT_1, "https://example.com/b", Set.of("order.created"));
        service.create(CLIENT_2, "https://example.com/c", Set.of("order.created"));

        List<Subscription> result = service.listByClient(CLIENT_1);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(s -> s.getClientId().equals(CLIENT_1));
    }

    @Test
    void getByIdFailsWhenTheSubscriptionBelongsToAnotherClient() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        assertThatThrownBy(() -> service.getById(CLIENT_2, created.getId()))
                .isInstanceOf(SubscriptionNotFoundException.class);
    }

    @Test
    void deleteDoesNotRemoveSubscriptionsOfAnotherClient() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        service.delete(CLIENT_2, created.getId());

        assertThat(repository.findById(created.getId())).isPresent();
    }

    @Test
    void getSigningSecretReturnsTheSecretOfTheSubscription() {
        Subscription created = service.create(CLIENT_1, "https://example.com/hook", Set.of("order.created"));

        assertThat(service.getSigningSecret(created.getId())).isEqualTo(created.getSigningSecret());
    }

    @Test
    void getSigningSecretFailsWhenNotFound() {
        assertThatThrownBy(() -> service.getSigningSecret(UUID.randomUUID()))
                .isInstanceOf(SubscriptionNotFoundException.class);
    }
}
