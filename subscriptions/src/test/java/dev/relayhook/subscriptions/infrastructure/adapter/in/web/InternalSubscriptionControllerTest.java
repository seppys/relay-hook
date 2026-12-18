package dev.relayhook.subscriptions.infrastructure.adapter.in.web;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.relayhook.subscriptions.application.port.in.FindSubscriptionsByEventTypeUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSigningSecretUseCase;
import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;
import dev.relayhook.subscriptions.infrastructure.config.SecurityConfig;

@WebMvcTest(InternalSubscriptionController.class)
@Import(SecurityConfig.class)
class InternalSubscriptionControllerTest {

    private static final UUID CLIENT_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FindSubscriptionsByEventTypeUseCase findUseCase;
    @MockitoBean
    private GetSigningSecretUseCase secretUseCase;

    private Subscription sample() {
        return Subscription.create(CLIENT_ID, "https://example.com/hook", Set.of("order.created"));
    }

    @Test
    void findByEventTypeReturnsIdAndUrl() throws Exception {
        Subscription s = sample();
        given(findUseCase.findByEventType(CLIENT_ID, "order.created")).willReturn(List.of(s));

        mockMvc.perform(get("/internal/subscriptions")
                        .param("clientId", CLIENT_ID.toString())
                        .param("eventType", "order.created"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(s.getId().toString()))
                .andExpect(jsonPath("$[0].url").value("https://example.com/hook"))
                .andExpect(jsonPath("$[0].signingSecret").doesNotExist());
    }

    @Test
    void signingSecretReturnsSecret() throws Exception {
        Subscription s = sample();
        given(secretUseCase.getSigningSecret(s.getId())).willReturn(s.getSigningSecret());

        mockMvc.perform(get("/internal/subscriptions/{id}/signing-secret", s.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signingSecret").value(s.getSigningSecret()));
    }

    @Test
    void signingSecretReturns404WhenMissing() throws Exception {
        UUID id = UUID.randomUUID();
        given(secretUseCase.getSigningSecret(id)).willThrow(new SubscriptionNotFoundException(id));

        mockMvc.perform(get("/internal/subscriptions/{id}/signing-secret", id))
                .andExpect(status().isNotFound());
    }
}
