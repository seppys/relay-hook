package dev.relayhook.auth.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.auth.domain.exception.InvalidCredentialsException;
import dev.relayhook.auth.domain.model.User;

class LoginServiceTest {

    private User ana;
    private LoginService service;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository repository = new InMemoryUserRepository();
        FakePasswordHasher hasher = new FakePasswordHasher();
        ana = new RegisterUserService(repository, hasher).register("ana@example.com", "secret-pass");
        service = new LoginService(repository, hasher, user -> "token-of-" + user.getId());
    }

    @Test
    void returnsTokenForValidCredentials() {
        assertThat(service.login("ana@example.com", "secret-pass")).isEqualTo("token-of-" + ana.getId());
    }

    @Test
    void emailIsCaseInsensitive() {
        assertThat(service.login("ANA@example.com", "secret-pass")).isEqualTo("token-of-" + ana.getId());
    }

    @Test
    void failsWithWrongPassword() {
        assertThatThrownBy(() -> service.login("ana@example.com", "wrong-pass"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void failsWithUnknownEmail() {
        assertThatThrownBy(() -> service.login("nobody@example.com", "secret-pass"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void failsWithoutCredentials() {
        assertThatThrownBy(() -> service.login(null, null))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
