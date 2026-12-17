package dev.relayhook.dispatcher.application.port.out;

import java.util.UUID;

public class WebhookSendException extends RuntimeException {
    public WebhookSendException(UUID deliveryId, Throwable cause) {
        super("Could not send delivery " + deliveryId, cause);
    }
}
