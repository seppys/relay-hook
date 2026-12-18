package dev.relayhook.auth.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.relayhook.auth.application.port.out.PasswordHasher;
import dev.relayhook.auth.application.port.out.TokenIssuer;
import dev.relayhook.auth.application.port.out.UserRepository;
import dev.relayhook.auth.application.service.LoginService;
import dev.relayhook.auth.application.service.RegisterUserService;

@Configuration
class BeanConfig {

    @Bean
    RegisterUserService registerUserService(UserRepository userRepository, PasswordHasher passwordHasher) {
        return new RegisterUserService(userRepository, passwordHasher);
    }

    @Bean
    LoginService loginService(UserRepository userRepository, PasswordHasher passwordHasher, TokenIssuer tokenIssuer) {
        return new LoginService(userRepository, passwordHasher, tokenIssuer);
    }
}
