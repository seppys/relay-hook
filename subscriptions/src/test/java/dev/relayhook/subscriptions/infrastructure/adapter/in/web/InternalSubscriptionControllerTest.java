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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.relayhook.subscriptions.application.port.in.FindSubscriptionsByEventTypeUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSubscriptionUseCase;
import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;

@WebMvcTest(InternalSubscriptionController.class)
class InternalSubscriptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FindSubscriptionsByEventTypeUseCase findUseCase;
    @MockitoBean
    private GetSubscriptionUseCase getUseCase;

    private Subscription sample() {
        return Subscription.create("client-1", "https://example.com/hook", Set.of("order.created"));
    }

    @Test
    void findByEventTypeReturnsIdAndUrl() throws Exception {
        Subscription s = sample();
        given(findUseCase.findByEventType("client-1", "order.created")).willReturn(List.of(s));

        mockMvc.perform(get("/internal/subscriptions").param("clientId", "client-1").param("eventType", "order.created"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(s.getId().toString()))
                .andExpect(jsonPath("$[0].url").value("https://example.com/hook"))
                .andExpect(jsonPath("$[0].signingSecret").doesNotExist());
    }

    @Test
    void signingSecretReturnsSecret() throws Exception {
        Subscription s = sample();
        given(getUseCase.getById(s.getId())).willReturn(s);

        mockMvc.perform(get("/internal/subscriptions/{id}/signing-secret", s.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signingSecret").value(s.getSigningSecret()));
    }

    @Test
    void signingSecretReturns404WhenMissing() throws Exception {
        UUID id = UUID.randomUUID();
        given(getUseCase.getById(id)).willThrow(new SubscriptionNotFoundException(id));

        mockMvc.perform(get("/internal/subscriptions/{id}/signing-secret", id))
                .andExpect(status().isNotFound());
    }
}
