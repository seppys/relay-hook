package dev.relayhook.auth.infrastructure.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.relayhook.auth.application.port.in.LoginUseCase;
import dev.relayhook.auth.application.port.in.RegisterUserUseCase;
import dev.relayhook.auth.domain.exception.EmailAlreadyRegisteredException;
import dev.relayhook.auth.domain.exception.InvalidCredentialsException;
import dev.relayhook.auth.domain.model.User;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegisterUserUseCase registerUser;
    @MockitoBean
    private LoginUseCase login;

    private static final String CREDENTIALS = "{\"email\":\"ana@example.com\",\"password\":\"secret-pass\"}";

    @Test
    void registerReturns201WithoutThePassword() throws Exception {
        User user = User.create("ana@example.com", "hash");
        given(registerUser.register("ana@example.com", "secret-pass")).willReturn(user);

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerReturns409WhenEmailIsTaken() throws Exception {
        given(registerUser.register(any(), any())).willThrow(new EmailAlreadyRegisteredException("ana@example.com"));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isConflict());
    }

    @Test
    void registerReturns400WithInvalidData() throws Exception {
        given(registerUser.register(any(), any())).willThrow(new IllegalArgumentException("password must have at least 8 characters"));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("password must have at least 8 characters"));
    }

    @Test
    void loginReturnsTheToken() throws Exception {
        given(login.login("ana@example.com", "secret-pass")).willReturn("the-token");

        mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("the-token"));
    }

    @Test
    void loginReturns401WithWrongCredentials() throws Exception {
        given(login.login(any(), any())).willThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isUnauthorized());
    }
}
