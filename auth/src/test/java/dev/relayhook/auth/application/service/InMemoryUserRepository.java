package dev.relayhook.auth.application.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import dev.relayhook.auth.application.port.out.UserRepository;
import dev.relayhook.auth.domain.model.User;

class InMemoryUserRepository implements UserRepository {

    private final Map<UUID, User> store = new LinkedHashMap<>();

    @Override
    public User save(User user) {
        store.put(user.getId(), user);
        return user;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return store.values().stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }
}
