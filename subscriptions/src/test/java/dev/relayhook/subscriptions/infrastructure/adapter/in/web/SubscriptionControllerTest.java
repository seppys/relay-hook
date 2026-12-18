package dev.relayhook.subscriptions.infrastructure.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import dev.relayhook.subscriptions.application.port.in.CreateSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.DeleteSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.ListClientSubscriptionsUseCase;
import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;
import dev.relayhook.subscriptions.infrastructure.config.SecurityConfig;

@WebMvcTest(SubscriptionController.class)
@Import(SecurityConfig.class)
class SubscriptionControllerTest {

    private static final UUID CLIENT_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateSubscriptionUseCase createUseCase;
    @MockitoBean
    private GetSubscriptionUseCase getUseCase;
    @MockitoBean
    private ListClientSubscriptionsUseCase listUseCase;
    @MockitoBean
    private DeleteSubscriptionUseCase deleteUseCase;

    private RequestPostProcessor authenticated() {
        return jwt().jwt(token -> token.subject(CLIENT_ID.toString()));
    }

    private Subscription sample() {
        return Subscription.create(CLIENT_ID, "https://example.com/hook", Set.of("order.created"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        Subscription created = sample();
        given(createUseCase.create(any(), any(), any())).willReturn(created);

        mockMvc.perform(post("/subscriptions")
                        .with(authenticated())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url":"https://example.com/hook","eventTypes":["order.created"]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/subscriptions/" + created.getId()))
                .andExpect(jsonPath("$.id").value(created.getId().toString()))
                .andExpect(jsonPath("$.clientId").value(CLIENT_ID.toString()))
                .andExpect(jsonPath("$.signingSecret").value(created.getSigningSecret()));
    }

    @Test
    void createTakesTheClientFromTheToken() throws Exception {
        given(createUseCase.create(any(), any(), any())).willReturn(sample());

        mockMvc.perform(post("/subscriptions")
                .with(authenticated())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"url":"https://example.com/hook","eventTypes":["order.created"]}
                        """));

        verify(createUseCase).create(CLIENT_ID, "https://example.com/hook", Set.of("order.created"));
    }

    @Test
    void createWithInvalidDataReturns400() throws Exception {
        given(createUseCase.create(any(), any(), any())).willThrow(new IllegalArgumentException("url must be a valid http(s) URL"));

        mockMvc.perform(post("/subscriptions")
                        .with(authenticated())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url":"nope","eventTypes":["order.created"]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("url must be a valid http(s) URL"));
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/subscriptions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getByIdReturnsSubscription() throws Exception {
        Subscription s = sample();
        given(getUseCase.getById(CLIENT_ID, s.getId())).willReturn(s);

        mockMvc.perform(get("/subscriptions/{id}", s.getId()).with(authenticated()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://example.com/hook"))
                .andExpect(jsonPath("$.signingSecret").doesNotExist());
    }

    @Test
    void getByIdReturns404WhenMissing() throws Exception {
        UUID id = UUID.randomUUID();
        given(getUseCase.getById(CLIENT_ID, id)).willThrow(new SubscriptionNotFoundException(id));

        mockMvc.perform(get("/subscriptions/{id}", id).with(authenticated()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByIdWithMalformedIdReturns400() throws Exception {
        mockMvc.perform(get("/subscriptions/not-a-uuid").with(authenticated()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listReturnsTheSubscriptionsOfTheClientInTheToken() throws Exception {
        given(listUseCase.listByClient(CLIENT_ID)).willReturn(List.of(sample(), sample()));

        mockMvc.perform(get("/subscriptions").with(authenticated()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void deleteReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/subscriptions/{id}", id).with(authenticated()))
                .andExpect(status().isNoContent());

        verify(deleteUseCase).delete(CLIENT_ID, id);
    }
}
