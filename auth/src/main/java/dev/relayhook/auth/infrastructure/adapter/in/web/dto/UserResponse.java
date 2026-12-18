package dev.relayhook.auth.infrastructure.adapter.in.web.dto;

import java.util.UUID;

import dev.relayhook.auth.domain.model.User;

public record UserResponse(UUID id, String email) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail());
    }
}
