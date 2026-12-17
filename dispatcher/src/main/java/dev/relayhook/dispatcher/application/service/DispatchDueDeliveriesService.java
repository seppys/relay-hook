package dev.relayhook.dispatcher.application.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import dev.relayhook.dispatcher.application.port.in.DispatchDueDeliveriesUseCase;
import dev.relayhook.dispatcher.application.port.out.DeliveryRepository;
import dev.relayhook.dispatcher.application.port.out.SigningSecretProvider;
import dev.relayhook.dispatcher.application.port.out.SigningSecretUnavailableException;
import dev.relayhook.dispatcher.application.port.out.WebhookSendException;
import dev.relayhook.dispatcher.application.port.out.WebhookSender;
import dev.relayhook.dispatcher.domain.model.Delivery;

public class DispatchDueDeliveriesService implements DispatchDueDeliveriesUseCase {

    private final DeliveryRepository repository;
    private final SigningSecretProvider secretProvider;
    private final WebhookSender sender;
    private final int batchSize;
    private final int maxAttempts;

    public DispatchDueDeliveriesService(DeliveryRepository repository, SigningSecretProvider secretProvider,
                                        WebhookSender sender, int batchSize, int maxAttempts) {
        this.repository = repository;
        this.secretProvider = secretProvider;
        this.sender = sender;
        this.batchSize = batchSize;
        this.maxAttempts = maxAttempts;
    }

    @Override
    @Transactional
    public int dispatch() {
        Instant now = Instant.now();
        int processed = 0;
        for (Delivery delivery : repository.findDue(now, batchSize)) {
            try {
                repository.save(attempt(delivery, now));
            } catch (SigningSecretUnavailableException e) {
                break;
            }
            processed++;
        }
        return processed;
    }

    private Delivery attempt(Delivery delivery, Instant now) {
        Optional<String> secret = secretProvider.findBySubscriptionId(delivery.getSubscriptionId());
        if (secret.isEmpty()) {
            return delivery.failed();
        }
        try {
            sender.send(delivery, secret.get());
            return delivery.delivered();
        } catch (WebhookSendException e) {
            if (delivery.getAttempts() + 1 >= maxAttempts) {
                return delivery.failed();
            }
            return delivery.retryAt(now.plus(backoff(delivery.getAttempts())));
        }
    }

    private Duration backoff(int attempts) {
        return Duration.ofSeconds(30L * (1L << attempts));
    }
}
