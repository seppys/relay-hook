package dev.relayhook.dispatcher.infrastructure.adapter.out.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import dev.relayhook.dispatcher.application.port.out.WebhookSendException;
import dev.relayhook.dispatcher.domain.model.Delivery;

class HttpWebhookSenderTest {

    private HttpServer server;
    private int responseStatus;
    private final AtomicReference<HttpExchange> lastExchange = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final HttpWebhookSender sender = new HttpWebhookSender(2000);

    @BeforeEach
    void startServer() throws Exception {
        responseStatus = 200;
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/hook", exchange -> {
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            lastExchange.set(exchange);
            exchange.sendResponseHeaders(responseStatus, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private Delivery deliveryToServer() {
        String url = "http://localhost:" + server.getAddress().getPort() + "/hook";
        return Delivery.create(UUID.randomUUID(), UUID.randomUUID(), url, "order.created", "{\"a\":1}");
    }

    private String hmac(String content, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void sendsThePayloadAsTheBody() {
        sender.send(deliveryToServer(), "secret");

        assertThat(lastBody.get()).isEqualTo("{\"a\":1}");
    }

    @Test
    void signsTimestampAndBodyWithTheSecret() throws Exception {
        sender.send(deliveryToServer(), "secret");

        String header = lastExchange.get().getRequestHeaders().getFirst("X-Relay-Signature");
        String[] parts = header.split(",");
        String timestamp = parts[0].substring("t=".length());
        String signature = parts[1].substring("v1=".length());
        assertThat(signature).isEqualTo(hmac(timestamp + "." + "{\"a\":1}", "secret"));
    }

    @Test
    void sendsEventAndDeliveryIdentifiers() {
        Delivery delivery = deliveryToServer();

        sender.send(delivery, "secret");

        var headers = lastExchange.get().getRequestHeaders();
        assertThat(headers.getFirst("X-Relay-Event-Id")).isEqualTo(delivery.getEventId().toString());
        assertThat(headers.getFirst("X-Relay-Delivery-Id")).isEqualTo(delivery.getId().toString());
        assertThat(headers.getFirst("X-Relay-Event-Type")).isEqualTo("order.created");
    }

    @Test
    void failsOnServerError() {
        responseStatus = 500;

        assertThatThrownBy(() -> sender.send(deliveryToServer(), "secret"))
                .isInstanceOf(WebhookSendException.class);
    }

    @Test
    void failsOnClientError() {
        responseStatus = 404;

        assertThatThrownBy(() -> sender.send(deliveryToServer(), "secret"))
                .isInstanceOf(WebhookSendException.class);
    }

    @Test
    void failsOnRedirect() {
        responseStatus = 302;

        assertThatThrownBy(() -> sender.send(deliveryToServer(), "secret"))
                .isInstanceOf(WebhookSendException.class);
    }

    @Test
    void failsWhenNobodyIsListening() {
        Delivery delivery = deliveryToServer();
        server.stop(0);

        assertThatThrownBy(() -> sender.send(delivery, "secret"))
                .isInstanceOf(WebhookSendException.class);
    }

    @Test
    void failsWhenTheUrlIsMalformed() {
        Delivery delivery = Delivery.create(UUID.randomUUID(), UUID.randomUUID(), "http://bad host/hook", "order.created", "{}");

        assertThatThrownBy(() -> sender.send(delivery, "secret"))
                .isInstanceOf(WebhookSendException.class);
    }
}
