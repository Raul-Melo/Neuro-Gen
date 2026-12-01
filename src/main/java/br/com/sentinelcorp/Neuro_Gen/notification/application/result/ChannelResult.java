package br.com.sentinelcorp.Neuro_Gen.notification.application.result;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;

/** Canal de notificação de um usuário, incluindo a janela de silêncio (RF-03.8). */
public record ChannelResult(
        String id,
        String channelType,
        String endpoint,
        boolean active,
        String silenceStart,
        String silenceEnd) {

    public static ChannelResult from(NotificationChannel c) {
        return new ChannelResult(
                c.id().toString(),
                c.type().name(),
                c.endpoint(),
                c.active(),
                c.silenceStart() == null ? null : c.silenceStart().toString(),
                c.silenceEnd() == null ? null : c.silenceEnd().toString());
    }
}
