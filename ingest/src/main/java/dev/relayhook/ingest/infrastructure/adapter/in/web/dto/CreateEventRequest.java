package dev.relayhook.ingest.infrastructure.adapter.in.web.dto;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;

public record CreateEventRequest(UUID clientId, String type, JsonNode payload) {
}
