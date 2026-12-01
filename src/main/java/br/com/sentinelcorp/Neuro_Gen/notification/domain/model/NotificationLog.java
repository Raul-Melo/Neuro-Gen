package br.com.sentinelcorp.Neuro_Gen.notification.domain.model;

import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;

import java.time.Instant;
import java.util.UUID;

/**
 * Registro de uma notificação entregue, base da central in-app (RF-03.7) e da confirmação de
 * leitura com origem (RF-03.4).
 */
public class NotificationLog {

    private final UUID id;
    private final UserId userId;
    private final UUID reminderId;
    private final ChannelType channelType;
    private final String title;
    private NotificationStatus status;
    private final Instant sentAt;
    private Instant deliveredAt;
    private Instant confirmedAt;
    private String confirmedOrigin;
    private String failureReason;

    public NotificationLog(UUID id, UserId userId, UUID reminderId, ChannelType channelType,
                           String title, NotificationStatus status, Instant sentAt,
                           Instant deliveredAt, Instant confirmedAt, String confirmedOrigin,
                           String failureReason) {
        this.id = id;
        this.userId = userId;
        this.reminderId = reminderId;
        this.channelType = channelType;
        this.title = title;
        this.status = status;
        this.sentAt = sentAt;
        this.deliveredAt = deliveredAt;
        this.confirmedAt = confirmedAt;
        this.confirmedOrigin = confirmedOrigin;
        this.failureReason = failureReason;
    }

    public static NotificationLog sent(UserId userId, UUID reminderId, ChannelType channelType, String title) {
        Instant now = Instant.now();
        return new NotificationLog(UUID.randomUUID(), userId, reminderId, channelType, title,
                NotificationStatus.SENT, now, now, null, null, null);
    }

    public static NotificationLog suppressed(UserId userId, UUID reminderId, ChannelType channelType, String title) {
        return new NotificationLog(UUID.randomUUID(), userId, reminderId, channelType, title,
                NotificationStatus.SUPPRESSED, Instant.now(), null, null, null,
                "Retida pela janela de silêncio");
    }

    public static NotificationLog failed(UserId userId, UUID reminderId, ChannelType channelType,
                                         String title, String reason) {
        return new NotificationLog(UUID.randomUUID(), userId, reminderId, channelType, title,
                NotificationStatus.FAILED, Instant.now(), null, null, null, reason);
    }

    /** Confirma a leitura registrando o momento e a origem (dispositivo) — RF-03.4. */
    public void confirm(Instant when, String origin) {
        this.status = NotificationStatus.CONFIRMED;
        this.confirmedAt = when;
        this.confirmedOrigin = origin;
    }

    public boolean isConfirmed() {
        return status == NotificationStatus.CONFIRMED;
    }

    public UUID id() { return id; }
    public UserId userId() { return userId; }
    public UUID reminderId() { return reminderId; }
    public ChannelType channelType() { return channelType; }
    public String title() { return title; }
    public NotificationStatus status() { return status; }
    public Instant sentAt() { return sentAt; }
    public Instant deliveredAt() { return deliveredAt; }
    public Instant confirmedAt() { return confirmedAt; }
    public String confirmedOrigin() { return confirmedOrigin; }
    public String failureReason() { return failureReason; }
}
