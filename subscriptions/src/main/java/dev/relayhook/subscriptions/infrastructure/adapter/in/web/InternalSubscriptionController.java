package dev.relayhook.subscriptions.infrastructure.adapter.in.web;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.relayhook.subscriptions.application.port.in.FindSubscriptionsByEventTypeUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSigningSecretUseCase;
import dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto.SigningSecretResponse;
import dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto.SubscriptionTargetResponse;

@RestController
@RequestMapping("/internal/subscriptions")
class InternalSubscriptionController {

    private final FindSubscriptionsByEventTypeUseCase findUseCase;
    private final GetSigningSecretUseCase secretUseCase;

    InternalSubscriptionController(FindSubscriptionsByEventTypeUseCase findUseCase, GetSigningSecretUseCase secretUseCase) {
        this.findUseCase = findUseCase;
        this.secretUseCase = secretUseCase;
    }

    @GetMapping
    List<SubscriptionTargetResponse> findByEventType(@RequestParam UUID clientId, @RequestParam String eventType) {
        return findUseCase.findByEventType(clientId, eventType).stream().map(SubscriptionTargetResponse::from).toList();
    }

    @GetMapping("/{id}/signing-secret")
    SigningSecretResponse getSigningSecret(@PathVariable UUID id) {
        return new SigningSecretResponse(secretUseCase.getSigningSecret(id));
    }
}
