package dev.relayhook.ingest.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.relayhook.ingest.application.port.out.EventPublisher;
import dev.relayhook.ingest.application.port.out.EventRepository;
import dev.relayhook.ingest.application.port.out.OutboxRepository;
import dev.relayhook.ingest.application.service.AcceptEventService;
import dev.relayhook.ingest.application.service.PublishPendingEventsService;

@Configuration
class BeanConfig {

    @Bean
    AcceptEventService acceptEventService(EventRepository eventRepository, OutboxRepository outboxRepository) {
        return new AcceptEventService(eventRepository, outboxRepository);
    }

    @Bean
    PublishPendingEventsService publishPendingEventsService(OutboxRepository outboxRepository,
                                                            EventRepository eventRepository,
                                                            EventPublisher eventPublisher,
                                                            @Value("${ingest.outbox.batch-size}") int batchSize) {
        return new PublishPendingEventsService(outboxRepository, eventRepository, eventPublisher, batchSize);
    }
}
