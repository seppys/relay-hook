package dev.relayhook.dispatcher.application.port.out;

import dev.relayhook.dispatcher.domain.model.Delivery;

public interface WebhookSender {
    void send(Delivery delivery, String signingSecret);
}
