package dev.relayhook.ingest.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record CreateEventRequest(String type, JsonNode payload) {
}
