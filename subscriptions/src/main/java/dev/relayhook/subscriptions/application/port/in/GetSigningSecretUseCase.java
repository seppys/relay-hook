package dev.relayhook.subscriptions.application.port.in;

import java.util.UUID;

public interface GetSigningSecretUseCase {
    String getSigningSecret(UUID subscriptionId);
}
