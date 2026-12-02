package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

/** Canal de notificação de um usuário (tabela {@code ng_core.ng_notification_channels}). */
@Entity
@Table(name = "ng_notification_channels", schema = "ng_core")
@Getter
@Setter
@NoArgsConstructor
public class NotificationChannelEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "channel_type", nullable = false)
    private String channelType;

    @Column(nullable = false)
    private String endpoint;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "silence_start")
    private LocalTime silenceStart;

    @Column(name = "silence_end")
    private LocalTime silenceEnd;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
