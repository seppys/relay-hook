package dev.relayhook.auth.infrastructure.adapter.in.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import dev.relayhook.auth.application.port.in.LoginUseCase;
import dev.relayhook.auth.application.port.in.RegisterUserUseCase;
import dev.relayhook.auth.domain.model.User;
import dev.relayhook.auth.infrastructure.adapter.in.web.dto.LoginRequest;
import dev.relayhook.auth.infrastructure.adapter.in.web.dto.RegisterUserRequest;
import dev.relayhook.auth.infrastructure.adapter.in.web.dto.TokenResponse;
import dev.relayhook.auth.infrastructure.adapter.in.web.dto.UserResponse;

@RestController
class AuthController {

    private final RegisterUserUseCase registerUser;
    private final LoginUseCase login;

    AuthController(RegisterUserUseCase registerUser, LoginUseCase login) {
        this.registerUser = registerUser;
        this.login = login;
    }

    @PostMapping("/users")
    ResponseEntity<UserResponse> register(@RequestBody RegisterUserRequest request) {
        User user = registerUser.register(request.email(), request.password());
        return ResponseEntity.created(URI.create("/users/" + user.getId())).body(UserResponse.from(user));
    }

    @PostMapping("/login")
    TokenResponse login(@RequestBody LoginRequest request) {
        return new TokenResponse(login.login(request.email(), request.password()));
    }
}
