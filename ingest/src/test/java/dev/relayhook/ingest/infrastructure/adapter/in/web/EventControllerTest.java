package dev.relayhook.ingest.infrastructure.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.relayhook.ingest.application.port.in.AcceptEventUseCase;
import dev.relayhook.ingest.domain.model.Event;
import dev.relayhook.ingest.infrastructure.config.SecurityConfig;

@WebMvcTest(EventController.class)
@Import(SecurityConfig.class)
class EventControllerTest {

    private static final UUID CLIENT_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AcceptEventUseCase acceptEvent;

    private RequestPostProcessor authenticated() {
        return jwt().jwt(token -> token.subject(CLIENT_ID.toString()));
    }

    private String body(String payload) {
        return "{\"type\":\"order.created\",\"payload\":" + payload + "}";
    }

    @Test
    void acceptReturns202() throws Exception {
        Event event = Event.create(CLIENT_ID, "order.created", "{\"orderId\":42}", "key-1");
        given(acceptEvent.accept(any(), any(), any(), any())).willReturn(event);

        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("{\"orderId\":42}")))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(event.getId().toString()))
                .andExpect(jsonPath("$.type").value("order.created"));
    }

    @Test
    void acceptTakesTheClientFromTheToken() throws Exception {
        Event event = Event.create(CLIENT_ID, "order.created", "{}", "key-1");
        given(acceptEvent.accept(any(), any(), any(), any())).willReturn(event);

        mockMvc.perform(post("/events")
                .with(authenticated())
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("{}")));

        verify(acceptEvent).accept(eq(CLIENT_ID), any(), any(), any());
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/events")
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("{}")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptPassesThePayloadAsJsonText() throws Exception {
        Event event = Event.create(CLIENT_ID, "order.created", "{\"orderId\":42}", "key-1");
        given(acceptEvent.accept(any(), any(), any(), any())).willReturn(event);

        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("{ \"orderId\" : 42 }")));

        verify(acceptEvent).accept(eq(CLIENT_ID), eq("order.created"), eq("{\"orderId\":42}"), eq("key-1"));
    }

    @Test
    void missingIdempotencyKeyReturns400() throws Exception {
        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("{}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingPayloadReturns400() throws Exception {
        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"order.created\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("payload is required"));
    }

    @Test
    void invalidEventReturns400() throws Exception {
        given(acceptEvent.accept(any(), any(), any(), any())).willThrow(new IllegalArgumentException("type is required"));

        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("{}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("type is required"));
    }

    @Test
    void oversizedPayloadReturns413() throws Exception {
        String bigPayload = "\"" + "a".repeat(300 * 1024) + "\"";

        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(bigPayload)))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void duplicatedKeyRaceReturns409() throws Exception {
        given(acceptEvent.accept(any(), any(), any(), any())).willThrow(new DataIntegrityViolationException("duplicate"));

        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("{}")))
                .andExpect(status().isConflict());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/events")
                        .with(authenticated())
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }
}
