package br.com.sentinelcorp.Neuro_Gen.notification.domain.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Porta de integração com os lembretes da agenda (EPIC-02/03). O motor de notificações não conhece
 * a persistência de lembretes — apenas lê os que estão vencidos e devolve o avanço de estado.
 */
public interface DueReminderPort {

    /** Lembretes cujo {@code nextFireAt <= now} e ainda em estado disparável (SCHEDULED/SENT). */
    List<DueReminder> findDue(Instant now);

    /** Avança o lembrete após o disparo: incrementa repetições e reagenda o nudge (RF-03.2). */
    void markSent(UUID reminderId);

    /** Marca o lembrete como confirmado, encerrando o ciclo de nudge (RF-03.4). */
    void markConfirmed(UUID reminderId, Instant confirmedAt);
}
