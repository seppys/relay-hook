package dev.relayhook.subscriptions.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataSubscriptionRepository extends JpaRepository<SubscriptionEntity, UUID> {

    List<SubscriptionEntity> findByClientId(String clientId);

    @Query("select s from SubscriptionEntity s join s.eventTypes e where s.clientId = :clientId and e = :eventType")
    List<SubscriptionEntity> findByClientIdAndEventType(@Param("clientId") String clientId, @Param("eventType") String eventType);
}
