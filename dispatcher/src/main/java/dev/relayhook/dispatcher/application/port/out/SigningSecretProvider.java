package dev.relayhook.dispatcher.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface SigningSecretProvider {
    Optional<String> findBySubscriptionId(UUID subscriptionId);
}
