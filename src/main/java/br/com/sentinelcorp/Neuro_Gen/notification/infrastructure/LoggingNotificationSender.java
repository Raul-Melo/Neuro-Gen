package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationSender;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementação de desenvolvimento do {@link NotificationSender}: registra no log em vez de enviar
 * push/e-mail reais. Em produção, substituir por integração FCM/APNs/e-mail (RF-09.7).
 * Não registra conteúdo sensível, apenas metadados de entrega (RNF-OBS.1).
 */
@Component
public class LoggingNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationSender.class);

    @Override
    public boolean send(UserId userId, ChannelType channel, String endpoint, String title) {
        log.info("[NOTIFY] canal={} usuário={} título=\"{}\"", channel, userId.asString(), title);
        return true;
    }
}
