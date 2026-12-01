package br.com.sentinelcorp.Neuro_Gen.notification.domain.port;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;

/**
 * Porta de saída de entrega de notificação ao transporte real (push FCM/APNs, e-mail, SMS).
 * Em desenvolvimento, uma implementação de log registra o envio sem PII sensível (RNF-OBS.1).
 */
public interface NotificationSender {

    /** @return {@code true} se o transporte aceitou a entrega. */
    boolean send(UserId userId, ChannelType channel, String endpoint, String title);
}
