package dev.relayhook.subscriptions.infrastructure.adapter.in.web;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import dev.relayhook.subscriptions.application.port.in.CreateSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.DeleteSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.ListClientSubscriptionsUseCase;
import dev.relayhook.subscriptions.domain.model.Subscription;
import dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto.CreateSubscriptionRequest;
import dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto.CreatedSubscriptionResponse;
import dev.relayhook.subscriptions.infrastructure.adapter.in.web.dto.SubscriptionResponse;

@RestController
@RequestMapping("/subscriptions")
class SubscriptionController {

    private final CreateSubscriptionUseCase createUseCase;
    private final GetSubscriptionUseCase getUseCase;
    private final ListClientSubscriptionsUseCase listUseCase;
    private final DeleteSubscriptionUseCase deleteUseCase;

    SubscriptionController(CreateSubscriptionUseCase createUseCase,
                           GetSubscriptionUseCase getUseCase,
                           ListClientSubscriptionsUseCase listUseCase,
                           DeleteSubscriptionUseCase deleteUseCase) {
        this.createUseCase = createUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
        this.deleteUseCase = deleteUseCase;
    }

    @PostMapping
    ResponseEntity<CreatedSubscriptionResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                          @RequestBody CreateSubscriptionRequest request) {
        Subscription created = createUseCase.create(clientId(jwt), request.url(), request.eventTypes());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(CreatedSubscriptionResponse.from(created));
    }

    @GetMapping("/{id}")
    SubscriptionResponse getById(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SubscriptionResponse.from(getUseCase.getById(clientId(jwt), id));
    }

    @GetMapping
    List<SubscriptionResponse> listByClient(@AuthenticationPrincipal Jwt jwt) {
        return listUseCase.listByClient(clientId(jwt)).stream().map(SubscriptionResponse::from).toList();
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        deleteUseCase.delete(clientId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private UUID clientId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
