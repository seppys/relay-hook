package dev.relayhook.subscriptions.application.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.relayhook.subscriptions.application.port.in.CreateSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.DeleteSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.FindSubscriptionsByEventTypeUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.ListClientSubscriptionsUseCase;
import dev.relayhook.subscriptions.application.port.out.SubscriptionRepository;
import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;

public class SubscriptionService implements
        CreateSubscriptionUseCase,
        DeleteSubscriptionUseCase,
        GetSubscriptionUseCase,
        FindSubscriptionsByEventTypeUseCase,
        ListClientSubscriptionsUseCase {
    
    private final SubscriptionRepository repository;

    public SubscriptionService(SubscriptionRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Subscription> listByClient(String clientId) {
        return repository.findByClientId(clientId);
    }

    @Override
    public List<Subscription> findByEventType(String clientId, String eventType) {
        return repository.findByClientIdAndEventType(clientId, eventType);
    }

    @Override
    public Subscription getById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new SubscriptionNotFoundException(id));
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public Subscription create(String clientId, String url, Set<String> eventTypes) {
        Subscription subscription = Subscription.create(clientId, url, eventTypes);
        return repository.save(subscription);
    }
}
