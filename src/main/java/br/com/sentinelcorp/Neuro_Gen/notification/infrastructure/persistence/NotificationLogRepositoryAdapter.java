package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure.persistence;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationStatus;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationLogRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class NotificationLogRepositoryAdapter implements NotificationLogRepository {

    private final NotificationLogJpaRepository jpa;

    public NotificationLogRepositoryAdapter(NotificationLogJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public NotificationLog save(NotificationLog logEntry) {
        NotificationLogEntity e = jpa.findById(logEntry.id()).orElseGet(NotificationLogEntity::new);
        if (e.getCreatedAt() == null) {
            e.setCreatedAt(Instant.now());
        }
        e.setId(logEntry.id());
        e.setUserId(logEntry.userId().value());
        e.setReminderId(logEntry.reminderId());
        e.setChannelType(logEntry.channelType().name());
        e.setStatus(logEntry.status().name());
        e.setTitle(logEntry.title());
        e.setSentAt(logEntry.sentAt());
        e.setDeliveredAt(logEntry.deliveredAt());
        e.setConfirmedAt(logEntry.confirmedAt());
        e.setConfirmedOrigin(logEntry.confirmedOrigin());
        e.setFailureReason(logEntry.failureReason());
        return toDomain(jpa.save(e));
    }

    @Override
    public Optional<NotificationLog> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<NotificationLog> findByUserSince(UserId userId, Instant since) {
        return jpa.findByUserIdAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(userId.value(), since)
                .stream().map(this::toDomain).toList();
    }

    private NotificationLog toDomain(NotificationLogEntity e) {
        return new NotificationLog(
                e.getId(),
                new UserId(e.getUserId()),
                e.getReminderId(),
                ChannelType.valueOf(e.getChannelType()),
                e.getTitle(),
                NotificationStatus.valueOf(e.getStatus()),
                e.getSentAt(),
                e.getDeliveredAt(),
                e.getConfirmedAt(),
                e.getConfirmedOrigin(),
                e.getFailureReason());
    }
}
