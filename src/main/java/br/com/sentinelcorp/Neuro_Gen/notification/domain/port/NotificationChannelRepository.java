package br.com.sentinelcorp.Neuro_Gen.notification.domain.port;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída do agregado {@link NotificationChannel}. */
public interface NotificationChannelRepository {

    NotificationChannel save(NotificationChannel channel);

    Optional<NotificationChannel> findById(UUID id);

    Optional<NotificationChannel> findByUserAndType(UserId userId, ChannelType type);

    List<NotificationChannel> findByUser(UserId userId);
}
