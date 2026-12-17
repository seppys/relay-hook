package dev.relayhook.ingest.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataEventRepository extends JpaRepository<EventEntity, UUID> {

    Optional<EventEntity> findByClientIdAndIdempotencyKey(UUID clientId, String idempotencyKey);
}
