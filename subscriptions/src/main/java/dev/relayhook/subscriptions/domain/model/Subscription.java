package dev.relayhook.subscriptions.domain.model;

import java.net.URI;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

public class Subscription {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UUID id;
    private final String clientId;
    private final String url;
    private final Set<String> eventTypes;
    private final String signingSecret;

    private Subscription(UUID id, String clientId, String url, Set<String> eventTypes, String signingSecret) {
        if (id == null) throw new IllegalArgumentException("id is required");
        if (clientId == null || clientId.isBlank()) throw new IllegalArgumentException("clientId is required");
        if (!isValidUrl(url)) throw new IllegalArgumentException("url must be a valid http(s) URL");
        if (eventTypes == null || eventTypes.isEmpty()) throw new IllegalArgumentException("at least one event type is required");
        if (signingSecret == null || signingSecret.isBlank()) throw new IllegalArgumentException("signingSecret is required");

        this.id = id;
        this.clientId = clientId;
        this.url = url;
        this.eventTypes = Set.copyOf(eventTypes);
        this.signingSecret = signingSecret;
    }

    public static Subscription create(String clientId, String url, Set<String> eventTypes) {
        return new Subscription(UUID.randomUUID(), clientId, url, eventTypes, generateSigningSecret());
    }

    public static Subscription restore(UUID id, String clientId, String url, Set<String> eventTypes, String signingSecret) {
        return new Subscription(id, clientId, url, eventTypes, signingSecret);
    }

    public boolean listensTo(String eventType) {
        return eventTypes.contains(eventType);
    }

    private static String generateSigningSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static boolean isValidUrl(String url) {
        if (url == null) return false;
        try {
            URI uri = URI.create(url);
            return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) && uri.getHost() != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public UUID getId() { return id; }
    public String getClientId() { return clientId; }
    public String getUrl() { return url; }
    public Set<String> getEventTypes() { return eventTypes; }
    public String getSigningSecret() { return signingSecret; }
}
