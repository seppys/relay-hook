package dev.relayhook.auth.infrastructure.adapter.out.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import dev.relayhook.auth.application.port.out.UserRepository;
import dev.relayhook.auth.domain.model.User;

@Component
class UserPersistenceAdapter implements UserRepository {

    private final SpringDataUserRepository jpaRepository;

    UserPersistenceAdapter(SpringDataUserRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public User save(User user) {
        return toDomain(jpaRepository.save(toEntity(user)));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmailIgnoreCase(email).map(this::toDomain);
    }

    private UserEntity toEntity(User u) {
        return new UserEntity(u.getId(), u.getEmail(), u.getPasswordHash(), u.getCreatedAt());
    }

    private User toDomain(UserEntity e) {
        return User.restore(e.getId(), e.getEmail(), e.getPasswordHash(), e.getCreatedAt());
    }
}
