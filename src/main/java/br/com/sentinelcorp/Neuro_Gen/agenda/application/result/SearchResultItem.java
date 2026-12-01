package br.com.sentinelcorp.Neuro_Gen.agenda.application.result;

/**
 * Item unificado da busca global (RF-06.4). Representa uma tarefa ou evento que casou com os
 * critérios de busca.
 *
 * @param type       "TASK" ou "EVENT"
 * @param id         id do item
 * @param title      título
 * @param status     status da tarefa, ou tipo do evento
 * @param categoryId categoria associada (ou {@code null})
 * @param date       data de referência (vencimento da tarefa ou início do evento), ISO-8601
 */
public record SearchResultItem(
        String type,
        String id,
        String title,
        String status,
        String categoryId,
        String date) {
}
