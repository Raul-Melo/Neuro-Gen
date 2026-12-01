package br.com.sentinelcorp.Neuro_Gen.notification.application;

import br.com.sentinelcorp.Neuro_Gen.notification.application.result.ChannelResult;
import br.com.sentinelcorp.Neuro_Gen.notification.application.result.NotificationResult;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.exception.NotificationNotFoundException;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminderPort;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationChannelRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationLogRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ForbiddenAccessException;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Casos de uso do usuário sobre notificações (EPIC-03): configuração de canais e janela de silêncio
 * (RF-03.8), central in-app dos últimos 30 dias (RF-03.7) e confirmação de leitura (RF-03.4).
 */
@Service
public class NotificationUseCase {

    /** Janela da central in-app (RF-03.7). */
    static final int HISTORY_DAYS = 30;

    private final NotificationChannelRepository channels;
    private final NotificationLogRepository logs;
    private final DueReminderPort reminders;

    public NotificationUseCase(NotificationChannelRepository channels, NotificationLogRepository logs,
                               DueReminderPort reminders) {
        this.channels = channels;
        this.logs = logs;
        this.reminders = reminders;
    }

    /** Cria ou atualiza o canal do usuário para um tipo (endpoint + janela de silêncio). */
    @Transactional
    public ChannelResult upsertChannel(String userId, String type, String endpoint,
                                       String silenceStart, String silenceEnd) {
        UserId uid = UserId.of(userId);
        ChannelType channelType = parseType(type);
        LocalTime start = parseTime(silenceStart);
        LocalTime end = parseTime(silenceEnd);

        NotificationChannel channel = channels.findByUserAndType(uid, channelType)
                .map(existing -> {
                    existing.updateEndpoint(endpoint);
                    existing.setQuietWindow(start, end);
                    return existing;
                })
                .orElseGet(() -> NotificationChannel.create(uid, channelType, endpoint, start, end));
        return ChannelResult.from(channels.save(channel));
    }

    @Transactional(readOnly = true)
    public List<ChannelResult> listChannels(String userId) {
        return channels.findByUser(UserId.of(userId)).stream().map(ChannelResult::from).toList();
    }

    /** Histórico in-app: notificações dos últimos {@value #HISTORY_DAYS} dias (RF-03.7). */
    @Transactional(readOnly = true)
    public List<NotificationResult> history(String userId) {
        Instant since = Instant.now().minus(HISTORY_DAYS, ChronoUnit.DAYS);
        return logs.findByUserSince(UserId.of(userId), since).stream()
                .map(NotificationResult::from).toList();
    }

    /**
     * Confirma a leitura de uma notificação, registrando origem (RF-03.4) e encerrando o nudge do
     * lembrete associado (RF-03.2).
     */
    @Transactional
    public NotificationResult confirmRead(String userId, String notificationId, String origin) {
        UserId uid = UserId.of(userId);
        NotificationLog log = logs.findById(parseUuid(notificationId))
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
        if (!log.userId().equals(uid)) {
            throw new ForbiddenAccessException("Notificação", "não pertence ao usuário");
        }
        Instant now = Instant.now();
        log.confirm(now, origin == null || origin.isBlank() ? "unknown" : origin);
        NotificationLog saved = logs.save(log);
        if (log.reminderId() != null) {
            reminders.markConfirmed(log.reminderId(), now);
        }
        return NotificationResult.from(saved);
    }

    private static ChannelType parseType(String type) {
        try {
            return ChannelType.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ValidationException(
                    java.util.Map.of("channelType", "tipo de canal inválido: " + type));
        }
    }

    private static LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (Exception ex) {
            throw new br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ValidationException(
                    java.util.Map.of("silenceWindow", "horário inválido (use HH:mm): " + value));
        }
    }

    private static UUID parseUuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw new NotificationNotFoundException(id);
        }
    }
}
