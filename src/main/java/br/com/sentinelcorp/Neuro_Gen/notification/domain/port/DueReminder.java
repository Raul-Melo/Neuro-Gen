package br.com.sentinelcorp.Neuro_Gen.notification.domain.port;

import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;

import java.util.UUID;

/**
 * Projeção de um lembrete pronto para disparo: identifica o lembrete, seu dono e o título a exibir.
 * Produzida pela agenda (dona dos lembretes) e consumida pelo motor de notificações.
 *
 * @param reminderId id do lembrete (em {@code ng_core.ng_reminders})
 * @param userId     dono do evento/tarefa associado
 * @param title      título do evento/tarefa, exibido na notificação
 * @param critical   se o item é crítico (ignora a janela de silêncio — RF-03.8)
 */
public record DueReminder(UUID reminderId, UserId userId, String title, boolean critical) {
}
