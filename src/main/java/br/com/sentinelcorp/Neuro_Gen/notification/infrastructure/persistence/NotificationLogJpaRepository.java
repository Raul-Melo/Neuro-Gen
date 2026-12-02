package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationLogJpaRepository extends JpaRepository<NotificationLogEntity, UUID> {

    List<NotificationLogEntity> findByUserIdAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(
            UUID userId, Instant since);
}
