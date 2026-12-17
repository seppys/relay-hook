package dev.relayhook.subscriptions.infrastructure.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.relayhook.subscriptions.application.port.in.CreateSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.DeleteSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.GetSubscriptionUseCase;
import dev.relayhook.subscriptions.application.port.in.ListClientSubscriptionsUseCase;
import dev.relayhook.subscriptions.domain.exception.SubscriptionNotFoundException;
import dev.relayhook.subscriptions.domain.model.Subscription;

@WebMvcTest(SubscriptionController.class)
class SubscriptionControllerTest {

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

    private Subscription sample() {
        return Subscription.create("client-1", "https://example.com/hook", Set.of("order.created"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        Subscription created = sample();
        given(createUseCase.create(any(), any(), any())).willReturn(created);

        mockMvc.perform(post("/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clientId":"client-1","url":"https://example.com/hook","eventTypes":["order.created"]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/subscriptions/" + created.getId()))
                .andExpect(jsonPath("$.id").value(created.getId().toString()))
                .andExpect(jsonPath("$.clientId").value("client-1"))
                .andExpect(jsonPath("$.signingSecret").value(created.getSigningSecret()));
    }

    @Test
    void createWithInvalidDataReturns400() throws Exception {
        given(createUseCase.create(any(), any(), any())).willThrow(new IllegalArgumentException("url must be a valid http(s) URL"));

        mockMvc.perform(post("/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clientId":"client-1","url":"nope","eventTypes":["order.created"]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("url must be a valid http(s) URL"));
    }

    @Test
    void getByIdReturnsSubscription() throws Exception {
        Subscription s = sample();
        given(getUseCase.getById(s.getId())).willReturn(s);

        mockMvc.perform(get("/subscriptions/{id}", s.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://example.com/hook"))
                .andExpect(jsonPath("$.signingSecret").doesNotExist());
    }

    @Test
    void getByIdReturns404WhenMissing() throws Exception {
        UUID id = UUID.randomUUID();
        given(getUseCase.getById(id)).willThrow(new SubscriptionNotFoundException(id));

        mockMvc.perform(get("/subscriptions/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByIdWithMalformedIdReturns400() throws Exception {
        mockMvc.perform(get("/subscriptions/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listByClientReturnsList() throws Exception {
        given(listUseCase.listByClient("client-1")).willReturn(List.of(sample(), sample()));

        mockMvc.perform(get("/subscriptions").param("clientId", "client-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void deleteReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/subscriptions/{id}", id))
                .andExpect(status().isNoContent());

        verify(deleteUseCase).delete(id);
    }
}
