package dev.relayhook.ingest.application.port.out;

import java.util.List;
import java.util.UUID;

import dev.relayhook.ingest.domain.model.OutboxMessage;

public interface OutboxRepository {
    OutboxMessage save(OutboxMessage message);
    List<OutboxMessage> findPending(int limit);
    void deleteById(UUID id);
}
