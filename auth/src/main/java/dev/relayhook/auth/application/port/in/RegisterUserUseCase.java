package dev.relayhook.auth.application.port.in;

import dev.relayhook.auth.domain.model.User;

public interface RegisterUserUseCase {
    User register(String email, String password);
}
