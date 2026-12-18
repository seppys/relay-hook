package dev.relayhook.dispatcher.infrastructure.adapter.out.subscriptions;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import dev.relayhook.dispatcher.application.port.out.SigningSecretProvider;
import dev.relayhook.dispatcher.application.port.out.SigningSecretUnavailableException;
import dev.relayhook.dispatcher.application.port.out.SubscriptionFinder;
import dev.relayhook.dispatcher.application.port.out.SubscriptionTarget;

@Component
class SubscriptionsHttpClient implements SubscriptionFinder, SigningSecretProvider {

    private record SigningSecretResponse(String signingSecret) {
    }

    private final RestClient restClient;

    SubscriptionsHttpClient(@Value("${dispatcher.subscriptions.base-url}") String baseUrl,
                            @Value("${dispatcher.subscriptions.timeout-ms}") int timeoutMs) {
        Duration timeout = Duration.ofMillis(timeoutMs);
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(timeout).build());
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    @Override
    public List<SubscriptionTarget> findByEventType(UUID clientId, String eventType) {
        return restClient.get()
                .uri("/internal/subscriptions?clientId={clientId}&eventType={eventType}", clientId, eventType)
                .retrieve()
                .body(new ParameterizedTypeReference<List<SubscriptionTarget>>() { });
    }

    @Override
    public Optional<String> findBySubscriptionId(UUID subscriptionId) {
        try {
            SigningSecretResponse response = restClient.get()
                    .uri("/internal/subscriptions/{id}/signing-secret", subscriptionId)
                    .retrieve()
                    .body(SigningSecretResponse.class);
            return Optional.ofNullable(response).map(SigningSecretResponse::signingSecret);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new SigningSecretUnavailableException(subscriptionId, e);
        }
    }
}
