package dev.relayhook.dispatcher.application.service;

import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import dev.relayhook.dispatcher.application.port.in.CreateDeliveryUseCase;
import dev.relayhook.dispatcher.application.port.out.DeliveryRepository;
import dev.relayhook.dispatcher.application.port.out.SubscriptionFinder;
import dev.relayhook.dispatcher.application.port.out.SubscriptionTarget;
import dev.relayhook.dispatcher.domain.model.Delivery;

public class CreateDeliveryService implements CreateDeliveryUseCase {

    private final DeliveryRepository repository;
    private final SubscriptionFinder subscriptionFinder;

    public CreateDeliveryService(DeliveryRepository repository, SubscriptionFinder subscriptionFinder) {
        this.repository = repository;
        this.subscriptionFinder = subscriptionFinder;
    }

    @Override
    @Transactional
    public void create(UUID eventId, UUID clientId, String eventType, String eventPayload) {
        for (SubscriptionTarget target : subscriptionFinder.findByEventType(clientId, eventType)) {
            if (!repository.exists(eventId, target.id())) {
                repository.save(Delivery.create(eventId, target.id(), target.url(), eventType, eventPayload));
            }
        }
    }
}
