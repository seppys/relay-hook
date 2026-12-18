package dev.relayhook.dispatcher.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.dispatcher.application.port.out.SubscriptionTarget;
import dev.relayhook.dispatcher.domain.model.Delivery;
import dev.relayhook.dispatcher.domain.model.DeliveryStatus;

class CreateDeliveryServiceTest {

    private InMemoryDeliveryRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryDeliveryRepository();
    }

    private CreateDeliveryService serviceWith(SubscriptionTarget... targets) {
        return new CreateDeliveryService(repository, (clientId, eventType) -> List.of(targets));
    }

    @Test
    void createsOneDeliveryPerSubscription() {
        SubscriptionTarget first = new SubscriptionTarget(UUID.randomUUID(), "https://a.example.com/hook");
        SubscriptionTarget second = new SubscriptionTarget(UUID.randomUUID(), "https://b.example.com/hook");
        UUID eventId = UUID.randomUUID();

        serviceWith(first, second).create(eventId, UUID.randomUUID(), "order.created", "{}");

        assertThat(repository.findAll()).extracting(Delivery::getSubscriptionId)
                .containsExactly(first.id(), second.id());
        assertThat(repository.findAll()).allSatisfy(d -> {
            assertThat(d.getEventId()).isEqualTo(eventId);
            assertThat(d.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        });
    }

    @Test
    void createsNothingWhenNobodyIsSubscribed() {
        serviceWith().create(UUID.randomUUID(), UUID.randomUUID(), "order.created", "{}");

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void doesNotDuplicateDeliveriesWhenEventArrivesTwice() {
        SubscriptionTarget target = new SubscriptionTarget(UUID.randomUUID(), "https://a.example.com/hook");
        UUID eventId = UUID.randomUUID();
        CreateDeliveryService service = serviceWith(target);

        service.create(eventId, UUID.randomUUID(), "order.created", "{}");
        service.create(eventId, UUID.randomUUID(), "order.created", "{}");

        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void looksUpSubscriptionsOfTheEventOwner() {
        UUID clientId = UUID.randomUUID();
        List<UUID> askedFor = new ArrayList<>();
        CreateDeliveryService service = new CreateDeliveryService(repository, (owner, eventType) -> {
            askedFor.add(owner);
            return List.of();
        });

        service.create(UUID.randomUUID(), clientId, "order.created", "{}");

        assertThat(askedFor).containsExactly(clientId);
    }
}
