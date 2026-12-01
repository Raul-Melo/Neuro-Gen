package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Registro de notificação entregue (tabela {@code ng_core.ng_notification_logs}). */
@Entity
@Table(name = "ng_notification_logs", schema = "ng_core")
@Getter
@Setter
@NoArgsConstructor
public class NotificationLogEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "reminder_id")
    private UUID reminderId;

    @Column(name = "channel_type", nullable = false)
    private String channelType;

    @Column(nullable = false)
    private String status;

    private String title;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "confirmed_origin")
    private String confirmedOrigin;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
