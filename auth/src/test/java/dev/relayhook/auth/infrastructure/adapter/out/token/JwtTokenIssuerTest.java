package dev.relayhook.auth.infrastructure.adapter.out.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import dev.relayhook.auth.domain.model.User;

class JwtTokenIssuerTest {

    private static final String SECRET = "test-secret-with-at-least-32-bytes-long";

    private JwtDecoder decoderWith(String secret) {
        return NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Test
    void tokenCarriesTheUserIdAsSubject() {
        User user = User.create("ana@example.com", "hash");
        JwtTokenIssuer issuer = new JwtTokenIssuer(SECRET, 3600);

        Jwt jwt = decoderWith(SECRET).decode(issuer.issue(user));

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
    }

    @Test
    void tokenExpiresAfterTheConfiguredTime() {
        JwtTokenIssuer issuer = new JwtTokenIssuer(SECRET, 3600);

        Jwt jwt = decoderWith(SECRET).decode(issuer.issue(User.create("ana@example.com", "hash")));

        assertThat(jwt.getExpiresAt()).isAfter(Instant.now().plusSeconds(3500)).isBefore(Instant.now().plusSeconds(3700));
    }

    @Test
    void tokenIsRejectedWithAnotherSecret() {
        JwtTokenIssuer issuer = new JwtTokenIssuer(SECRET, 3600);
        String token = issuer.issue(User.create("ana@example.com", "hash"));

        assertThatThrownBy(() -> decoderWith("another-secret-with-at-least-32-bytes!!").decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsShortSecrets() {
        assertThatThrownBy(() -> new JwtTokenIssuer("short", 3600))
                .isInstanceOf(IllegalStateException.class);
    }
}
