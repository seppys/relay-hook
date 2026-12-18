package dev.relayhook.auth.application.service;

import dev.relayhook.auth.application.port.in.LoginUseCase;
import dev.relayhook.auth.application.port.out.PasswordHasher;
import dev.relayhook.auth.application.port.out.TokenIssuer;
import dev.relayhook.auth.application.port.out.UserRepository;
import dev.relayhook.auth.domain.exception.InvalidCredentialsException;
import dev.relayhook.auth.domain.model.User;

public class LoginService implements LoginUseCase {

    private final UserRepository repository;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;

    public LoginService(UserRepository repository, PasswordHasher passwordHasher, TokenIssuer tokenIssuer) {
        this.repository = repository;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
    }

    @Override
    public String login(String email, String password) {
        if (email == null || password == null) {
            throw new InvalidCredentialsException();
        }
        User user = repository.findByEmail(email)
                .filter(u -> passwordHasher.matches(password, u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return tokenIssuer.issue(user);
    }
}
