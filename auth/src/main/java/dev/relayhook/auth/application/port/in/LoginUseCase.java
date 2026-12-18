package dev.relayhook.auth.application.port.in;

public interface LoginUseCase {
    String login(String email, String password);
}
