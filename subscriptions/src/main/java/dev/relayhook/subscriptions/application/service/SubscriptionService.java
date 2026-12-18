package dev.relayhook.subscriptions.application.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.relayhook.subscriptions.application.port.in.CreateSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.DeleteSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.FindSubscriptionsByEventTypeUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSigningSecretUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.ListClientSubscriptionsUseCase;
import dev.relayhook.subscriptions.application.port.out.SubscriptionRepository;
import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;

public class SubscriptionService implements
        CreateSubscriptionUseCase,
        DeleteSubscriptionUseCase,
        GetSubscriptionUseCase,
        GetSigningSecretUseCase,
        FindSubscriptionsByEventTypeUseCase,
        ListClientSubscriptionsUseCase {
    
    private final SubscriptionRepository repository;

    public SubscriptionService(SubscriptionRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Subscription> listByClient(UUID clientId) {
        return repository.findByClientId(clientId);
    }

    @Override
    public List<Subscription> findByEventType(UUID clientId, String eventType) {
        return repository.findByClientIdAndEventType(clientId, eventType);
    }

    @Override
    public Subscription getById(UUID clientId, UUID id) {
        return repository.findById(id)
                .filter(s -> s.getClientId().equals(clientId))
                .orElseThrow(() -> new SubscriptionNotFoundException(id));
    }

    @Override
    public String getSigningSecret(UUID subscriptionId) {
        return repository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(subscriptionId))
                .getSigningSecret();
    }

    @Override
    public void delete(UUID clientId, UUID id) {
        repository.findById(id)
                .filter(s -> s.getClientId().equals(clientId))
                .ifPresent(s -> repository.deleteById(id));
    }

    @Override
    public Subscription create(UUID clientId, String url, Set<String> eventTypes) {
        Subscription subscription = Subscription.create(clientId, url, eventTypes);
        return repository.save(subscription);
    }
}
