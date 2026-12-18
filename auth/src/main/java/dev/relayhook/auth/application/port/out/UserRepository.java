package dev.relayhook.auth.application.port.out;

import java.util.Optional;

import dev.relayhook.auth.domain.model.User;

public interface UserRepository {
    User save(User user);
    Optional<User> findByEmail(String email);
}
