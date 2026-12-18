package dev.relayhook.subscriptions.application.port.in;

import java.util.List;
import java.util.UUID;

import dev.relayhook.subscriptions.domain.model.Subscription;

public interface ListClientSubscriptionsUseCase {
    List<Subscription> listByClient(UUID clientId);
}
