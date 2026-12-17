package dev.relayhook.dispatcher.infrastructure.adapter.in.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import dev.relayhook.dispatcher.application.port.in.DispatchDueDeliveriesUseCase;

@Component
class DeliveryPoller {

    private final DispatchDueDeliveriesUseCase dispatchDueDeliveries;

    DeliveryPoller(DispatchDueDeliveriesUseCase dispatchDueDeliveries) {
        this.dispatchDueDeliveries = dispatchDueDeliveries;
    }

    @Scheduled(fixedDelayString = "${dispatcher.delivery.poll-interval-ms:1000}")
    void poll() {
        dispatchDueDeliveries.dispatch();
    }
}
