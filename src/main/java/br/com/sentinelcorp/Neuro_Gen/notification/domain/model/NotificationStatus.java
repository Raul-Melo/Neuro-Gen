package br.com.sentinelcorp.Neuro_Gen.notification.domain.model;

/**
 * Ciclo de vida de uma notificação entregue (tabela {@code ng_core.ng_notification_logs}).
 *
 * <ul>
 *   <li>{@code SENT} — despachada ao canal;</li>
 *   <li>{@code DELIVERED} — confirmada pelo transporte (push/e-mail aceitou);</li>
 *   <li>{@code CONFIRMED} — o usuário confirmou a leitura (RF-03.4);</li>
 *   <li>{@code SUPPRESSED} — retida pela janela de silêncio para item não crítico (RF-03.8);</li>
 *   <li>{@code FAILED} — falha de entrega (aciona fallback — RF-03.3).</li>
 * </ul>
 */
public enum NotificationStatus {
    SENT,
    DELIVERED,
    CONFIRMED,
    SUPPRESSED,
    FAILED
}
