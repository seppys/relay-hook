package dev.relayhook.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.sun.net.httpserver.HttpServer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingTest {

    private static final List<String> received = new CopyOnWriteArrayList<>();
    private static final List<String> receivedAuthorization = new CopyOnWriteArrayList<>();
    private static final HttpServer downstream = startDownstream();

    @Autowired
    private WebTestClient client;

    @Value("${jwt.secret}")
    private String secret;

    private static HttpServer startDownstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                received.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath());
                String authorization = exchange.getRequestHeaders().getFirst("Authorization");
                if (authorization != null) receivedAuthorization.add(authorization);
                byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        String url = "http://localhost:" + downstream.getAddress().getPort();
        registry.add("GATEWAY_AUTH_URL", () -> url);
        registry.add("GATEWAY_SUBSCRIPTIONS_URL", () -> url);
        registry.add("GATEWAY_INGEST_URL", () -> url);
    }

    @AfterAll
    static void stopDownstream() {
        downstream.stop(0);
    }

    @BeforeEach
    void clear() {
        received.clear();
        receivedAuthorization.clear();
    }

    private String token(String signingSecret, Instant expiresAt) {
        SecretKeySpec key = new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(UUID.randomUUID().toString())
                .issuedAt(expiresAt.minusSeconds(3600))
                .expiresAt(expiresAt)
                .build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private String validToken() {
        return token(secret, Instant.now().plusSeconds(300));
    }

    @Test
    void registerAndLoginAreOpen() {
        client.post().uri("/users").contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isOk();
        client.post().uri("/login").contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isOk();

        assertThat(received).containsExactly("POST /users", "POST /login");
    }

    @Test
    void subscriptionsRequireAToken() {
        client.get().uri("/subscriptions").exchange().expectStatus().isUnauthorized();

        assertThat(received).isEmpty();
    }

    @Test
    void eventsRequireAToken() {
        client.post().uri("/events").contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isUnauthorized();

        assertThat(received).isEmpty();
    }

    @Test
    void subscriptionsAreForwardedWithTheTokenWhenItIsValid() {
        String token = validToken();

        client.get().uri("/subscriptions").headers(h -> h.setBearerAuth(token))
                .exchange().expectStatus().isOk();

        assertThat(received).containsExactly("GET /subscriptions");
        assertThat(receivedAuthorization).containsExactly("Bearer " + token);
    }

    @Test
    void eventsAreForwardedWhenTheTokenIsValid() {
        client.post().uri("/events").headers(h -> h.setBearerAuth(validToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isOk();

        assertThat(received).containsExactly("POST /events");
    }

    @Test
    void expiredTokenIsRejected() {
        String expired = token(secret, Instant.now().minusSeconds(60));

        client.get().uri("/subscriptions").headers(h -> h.setBearerAuth(expired))
                .exchange().expectStatus().isUnauthorized();

        assertThat(received).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String forged = token("another-secret-with-at-least-32-bytes!!", Instant.now().plusSeconds(300));

        client.get().uri("/subscriptions").headers(h -> h.setBearerAuth(forged))
                .exchange().expectStatus().isUnauthorized();

        assertThat(received).isEmpty();
    }

    @Test
    void internalEndpointsAreNeverRouted() {
        client.get().uri("/internal/subscriptions?clientId=" + UUID.randomUUID() + "&eventType=order.created")
                .headers(h -> h.setBearerAuth(validToken()))
                .exchange().expectStatus().isNotFound();

        assertThat(received).isEmpty();
    }

    @Test
    void internalEndpointsRequireATokenToo() {
        client.get().uri("/internal/subscriptions/" + UUID.randomUUID() + "/signing-secret")
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void healthProbesAreOpenAndNotRouted() {
        client.get().uri("/actuator/health/liveness").exchange().expectStatus().isOk();
        client.get().uri("/actuator/health/readiness").exchange().expectStatus().isOk();

        assertThat(received).isEmpty();
    }
}
