package dev.relayhook.dispatcher.application.port.out;

import java.util.UUID;

public class SigningSecretUnavailableException extends RuntimeException {
    public SigningSecretUnavailableException(UUID subscriptionId, Throwable cause) {
        super("Could not get signing secret of subscription " + subscriptionId, cause);
    }
}
