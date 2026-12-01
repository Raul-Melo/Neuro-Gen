package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure.persistence;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationChannelRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class NotificationChannelRepositoryAdapter implements NotificationChannelRepository {

    private final NotificationChannelJpaRepository jpa;

    public NotificationChannelRepositoryAdapter(NotificationChannelJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public NotificationChannel save(NotificationChannel channel) {
        NotificationChannelEntity e = jpa.findById(channel.id()).orElseGet(NotificationChannelEntity::new);
        boolean isNew = e.getCreatedAt() == null;
        e.setId(channel.id());
        e.setUserId(channel.userId().value());
        e.setChannelType(channel.type().name());
        e.setEndpoint(channel.endpoint());
        e.setActive(channel.active());
        e.setSilenceStart(channel.silenceStart());
        e.setSilenceEnd(channel.silenceEnd());
        Instant now = Instant.now();
        if (isNew) {
            e.setCreatedAt(now);
        }
        e.setUpdatedAt(now);
        return toDomain(jpa.save(e));
    }

    @Override
    public Optional<NotificationChannel> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<NotificationChannel> findByUserAndType(UserId userId, ChannelType type) {
        return jpa.findByUserIdAndChannelType(userId.value(), type.name()).map(this::toDomain);
    }

    @Override
    public List<NotificationChannel> findByUser(UserId userId) {
        return jpa.findByUserId(userId.value()).stream().map(this::toDomain).toList();
    }

    private NotificationChannel toDomain(NotificationChannelEntity e) {
        return new NotificationChannel(
                e.getId(),
                new UserId(e.getUserId()),
                ChannelType.valueOf(e.getChannelType()),
                e.getEndpoint(),
                e.isActive(),
                e.getSilenceStart(),
                e.getSilenceEnd());
    }
}
