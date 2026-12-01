package br.com.sentinelcorp.Neuro_Gen.notification.application.result;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;

/** Item da central de notificações in-app (RF-03.7). */
public record NotificationResult(
        String id,
        String reminderId,
        String channelType,
        String title,
        String status,
        String sentAt,
        String confirmedAt,
        String confirmedOrigin) {

    public static NotificationResult from(NotificationLog n) {
        return new NotificationResult(
                n.id().toString(),
                n.reminderId() == null ? null : n.reminderId().toString(),
                n.channelType().name(),
                n.title(),
                n.status().name(),
                n.sentAt() == null ? null : n.sentAt().toString(),
                n.confirmedAt() == null ? null : n.confirmedAt().toString(),
                n.confirmedOrigin());
    }
}
