package dev.relayhook.dispatcher.infrastructure.adapter.out.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import dev.relayhook.dispatcher.application.port.out.WebhookSendException;
import dev.relayhook.dispatcher.application.port.out.WebhookSender;
import dev.relayhook.dispatcher.domain.model.Delivery;

@Component
class HttpWebhookSender implements WebhookSender {

    private final RestClient restClient;

    HttpWebhookSender(@Value("${dispatcher.http.timeout-ms}") int timeoutMs) {
        Duration timeout = Duration.ofMillis(timeoutMs);
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(timeout).build());
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public void send(Delivery delivery, String signingSecret) {
        long timestamp = Instant.now().getEpochSecond();
        String body = delivery.getEventPayload();
        String signature = "t=" + timestamp + ",v1=" + sign(timestamp + "." + body, signingSecret);
        try {
            ResponseEntity<Void> response = restClient.post()
                    .uri(URI.create(delivery.getUrl()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Relay-Signature", signature)
                    .header("X-Relay-Event-Id", delivery.getEventId().toString())
                    .header("X-Relay-Event-Type", delivery.getEventType())
                    .header("X-Relay-Delivery-Id", delivery.getId().toString())
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new WebhookSendException(delivery.getId(),
                        new IllegalStateException("Unexpected status " + response.getStatusCode()));
            }
        } catch (RestClientException | IllegalArgumentException e) {
            throw new WebhookSendException(delivery.getId(), e);
        }
    }

    private String sign(String content, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
