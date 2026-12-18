package dev.relayhook.auth.application.port.out;

import dev.relayhook.auth.domain.model.User;

public interface TokenIssuer {
    String issue(User user);
}
