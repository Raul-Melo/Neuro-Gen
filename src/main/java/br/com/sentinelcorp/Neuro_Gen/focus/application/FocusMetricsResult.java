package br.com.sentinelcorp.Neuro_Gen.focus.application;

/**
 * Métrica de "tempo de foco efetivo" por período (RF-04.7). Considera apenas sessões concluídas
 * (COMPLETED); sessões canceladas não contam para o foco efetivo.
 *
 * @param from                  início do período (ISO-8601)
 * @param to                    fim do período (ISO-8601)
 * @param completedSessions     nº de sessões concluídas no período
 * @param effectiveFocusMinutes soma do tempo efetivo das sessões concluídas, em minutos
 * @param averageSessionMinutes média do tempo efetivo por sessão concluída, em minutos
 */
public record FocusMetricsResult(
        String from,
        String to,
        long completedSessions,
        long effectiveFocusMinutes,
        long averageSessionMinutes) {
}
