package dev.relayhook.auth.application.service;

import dev.relayhook.auth.application.port.in.RegisterUserUseCase;
import dev.relayhook.auth.application.port.out.PasswordHasher;
import dev.relayhook.auth.application.port.out.UserRepository;
import dev.relayhook.auth.domain.exception.EmailAlreadyRegisteredException;
import dev.relayhook.auth.domain.model.User;

public class RegisterUserService implements RegisterUserUseCase {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository repository;
    private final PasswordHasher passwordHasher;

    public RegisterUserService(UserRepository repository, PasswordHasher passwordHasher) {
        this.repository = repository;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public User register(String email, String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("password must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        User user = User.create(email, passwordHasher.hash(password));
        if (repository.findByEmail(user.getEmail()).isPresent()) {
            throw new EmailAlreadyRegisteredException(user.getEmail());
        }
        return repository.save(user);
    }
}
