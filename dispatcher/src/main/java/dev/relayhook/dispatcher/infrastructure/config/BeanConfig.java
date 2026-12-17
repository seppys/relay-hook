package dev.relayhook.dispatcher.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.relayhook.dispatcher.application.port.out.DeliveryRepository;
import dev.relayhook.dispatcher.application.port.out.SigningSecretProvider;
import dev.relayhook.dispatcher.application.port.out.SubscriptionFinder;
import dev.relayhook.dispatcher.application.port.out.WebhookSender;
import dev.relayhook.dispatcher.application.service.CreateDeliveryService;
import dev.relayhook.dispatcher.application.service.DispatchDueDeliveriesService;

@Configuration
class BeanConfig {

    @Bean
    CreateDeliveryService createDeliveryService(DeliveryRepository deliveryRepository,
                                                SubscriptionFinder subscriptionFinder) {
        return new CreateDeliveryService(deliveryRepository, subscriptionFinder);
    }

    @Bean
    DispatchDueDeliveriesService dispatchDueDeliveriesService(DeliveryRepository deliveryRepository,
                                                              SigningSecretProvider signingSecretProvider,
                                                              WebhookSender webhookSender,
                                                              @Value("${dispatcher.delivery.batch-size}") int batchSize,
                                                              @Value("${dispatcher.delivery.max-attempts}") int maxAttempts) {
        return new DispatchDueDeliveriesService(deliveryRepository, signingSecretProvider, webhookSender, batchSize, maxAttempts);
    }
}
