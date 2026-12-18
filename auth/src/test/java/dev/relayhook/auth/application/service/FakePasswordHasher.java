package dev.relayhook.auth.application.service;

import dev.relayhook.auth.application.port.out.PasswordHasher;

class FakePasswordHasher implements PasswordHasher {

    @Override
    public String hash(String password) {
        return "hashed:" + password;
    }

    @Override
    public boolean matches(String password, String hash) {
        return hash(password).equals(hash);
    }
}
