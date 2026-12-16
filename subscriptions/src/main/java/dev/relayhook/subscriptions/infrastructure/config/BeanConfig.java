package dev.relayhook.subscriptions.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.relayhook.subscriptions.application.port.out.SubscriptionRepository;
import dev.relayhook.subscriptions.application.service.SubscriptionService;

@Configuration
class BeanConfig {

    @Bean
    SubscriptionService subscriptionService(SubscriptionRepository repository) {
        return new SubscriptionService(repository);
    }
}
