package dev.relayhook.dispatcher.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.dispatcher.application.port.out.SigningSecretProvider;
import dev.relayhook.dispatcher.application.port.out.SigningSecretUnavailableException;
import dev.relayhook.dispatcher.application.port.out.WebhookSendException;
import dev.relayhook.dispatcher.application.port.out.WebhookSender;
import dev.relayhook.dispatcher.domain.model.Delivery;
import dev.relayhook.dispatcher.domain.model.DeliveryStatus;

class DispatchDueDeliveriesServiceTest {

    private static final int MAX_ATTEMPTS = 3;

    private InMemoryDeliveryRepository repository;
    private List<String> sentSecrets;
    private boolean receiverUp;
    private Optional<String> secret;
    private boolean subscriptionsUp;
    private DispatchDueDeliveriesService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryDeliveryRepository();
        sentSecrets = new ArrayList<>();
        receiverUp = true;
        secret = Optional.of("secret-1");
        subscriptionsUp = true;
        SigningSecretProvider secretProvider = subscriptionId -> {
            if (!subscriptionsUp) {
                throw new SigningSecretUnavailableException(subscriptionId, new RuntimeException("down"));
            }
            return secret;
        };
        WebhookSender sender = (delivery, signingSecret) -> {
            if (!receiverUp) {
                throw new WebhookSendException(delivery.getId(), new RuntimeException("down"));
            }
            sentSecrets.add(signingSecret);
        };
        service = new DispatchDueDeliveriesService(repository, secretProvider, sender, 10, MAX_ATTEMPTS);
    }

    private Delivery savedDelivery(int attempts, Instant nextAttemptAt) {
        return repository.save(Delivery.restore(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "https://example.com/hook", "order.created", "{}", DeliveryStatus.PENDING, attempts, nextAttemptAt));
    }

    @Test
    void sendsDueDeliveryAndMarksItDelivered() {
        Delivery delivery = savedDelivery(0, Instant.now().minusSeconds(1));

        int processed = service.dispatch();

        Delivery stored = repository.findById(delivery.getId()).orElseThrow();
        assertThat(processed).isEqualTo(1);
        assertThat(sentSecrets).containsExactly("secret-1");
        assertThat(stored.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(stored.getAttempts()).isEqualTo(1);
    }

    @Test
    void ignoresDeliveriesNotDueYet() {
        savedDelivery(0, Instant.now().plusSeconds(60));

        int processed = service.dispatch();

        assertThat(processed).isZero();
        assertThat(sentSecrets).isEmpty();
    }

    @Test
    void schedulesRetryWhenSendFails() {
        receiverUp = false;
        Delivery delivery = savedDelivery(0, Instant.now().minusSeconds(1));
        Instant before = Instant.now();

        service.dispatch();

        Delivery stored = repository.findById(delivery.getId()).orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(stored.getAttempts()).isEqualTo(1);
        assertThat(stored.getNextAttemptAt()).isAfter(before);
    }

    @Test
    void backoffGrowsWithEachAttempt() {
        receiverUp = false;
        Delivery first = savedDelivery(0, Instant.now().minusSeconds(1));
        Delivery second = savedDelivery(1, Instant.now().minusSeconds(1));

        service.dispatch();

        Instant firstNext = repository.findById(first.getId()).orElseThrow().getNextAttemptAt();
        Instant secondNext = repository.findById(second.getId()).orElseThrow().getNextAttemptAt();
        assertThat(secondNext).isAfter(firstNext);
    }

    @Test
    void marksDeliveryFailedWhenAttemptsAreExhausted() {
        receiverUp = false;
        Delivery delivery = savedDelivery(MAX_ATTEMPTS - 1, Instant.now().minusSeconds(1));

        service.dispatch();

        Delivery stored = repository.findById(delivery.getId()).orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(stored.getAttempts()).isEqualTo(MAX_ATTEMPTS);
        assertThat(stored.getNextAttemptAt()).isNull();
    }

    @Test
    void marksDeliveryFailedWhenSubscriptionNoLongerExists() {
        secret = Optional.empty();
        Delivery delivery = savedDelivery(0, Instant.now().minusSeconds(1));

        service.dispatch();

        assertThat(repository.findById(delivery.getId()).orElseThrow().getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(sentSecrets).isEmpty();
    }

    @Test
    void failedDeliveryIsNotPickedUpAgain() {
        secret = Optional.empty();
        savedDelivery(0, Instant.now().minusSeconds(1));
        service.dispatch();

        assertThat(service.dispatch()).isZero();
    }

    @Test
    void stopsTheBatchWithoutSpendingAttemptsWhenSubscriptionsIsDown() {
        subscriptionsUp = false;
        Delivery delivery = savedDelivery(0, Instant.now().minusSeconds(1));

        int processed = service.dispatch();

        Delivery stored = repository.findById(delivery.getId()).orElseThrow();
        assertThat(processed).isZero();
        assertThat(stored.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(stored.getAttempts()).isZero();
        assertThat(sentSecrets).isEmpty();
    }
}
