package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationChannelJpaRepository extends JpaRepository<NotificationChannelEntity, UUID> {

    List<NotificationChannelEntity> findByUserId(UUID userId);

    Optional<NotificationChannelEntity> findByUserIdAndChannelType(UUID userId, String channelType);
}
