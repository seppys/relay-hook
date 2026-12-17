package dev.relayhook.dispatcher.infrastructure.adapter.out.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

interface SpringDataDeliveryRepository extends JpaRepository<DeliveryEntity, UUID> {

    boolean existsByEventIdAndSubscriptionId(UUID eventId, UUID subscriptionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select d from DeliveryEntity d where d.status = 'PENDING' and d.nextAttemptAt <= :now order by d.nextAttemptAt")
    List<DeliveryEntity> findDue(@Param("now") Instant now, Pageable pageable);
}
