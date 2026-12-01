package br.com.sentinelcorp.Neuro_Gen.notification.domain.port;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída do agregado {@link NotificationLog} (central in-app, RF-03.7). */
public interface NotificationLogRepository {

    NotificationLog save(NotificationLog log);

    Optional<NotificationLog> findById(UUID id);

    /** Notificações do usuário a partir de {@code since}, mais recentes primeiro. */
    List<NotificationLog> findByUserSince(UserId userId, Instant since);
}
