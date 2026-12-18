package dev.relayhook.auth.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.relayhook.auth.domain.exception.EmailAlreadyRegisteredException;
import dev.relayhook.auth.domain.model.User;

class RegisterUserServiceTest {

    private InMemoryUserRepository repository;
    private RegisterUserService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
        service = new RegisterUserService(repository, new FakePasswordHasher());
    }

    @Test
    void registersUserWithHashedPassword() {
        User user = service.register("ana@example.com", "secret-pass");

        assertThat(repository.findByEmail("ana@example.com")).isPresent();
        assertThat(user.getPasswordHash()).isEqualTo("hashed:secret-pass");
    }

    @Test
    void failsWhenEmailIsAlreadyRegistered() {
        service.register("ana@example.com", "secret-pass");

        assertThatThrownBy(() -> service.register("ANA@example.com", "other-pass"))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    void failsWithShortPassword() {
        assertThatThrownBy(() -> service.register("ana@example.com", "short"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("password must have at least 8 characters");
    }

    @Test
    void failsWithoutPassword() {
        assertThatThrownBy(() -> service.register("ana@example.com", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void failsWithInvalidEmail() {
        assertThatThrownBy(() -> service.register("nope", "secret-pass"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
