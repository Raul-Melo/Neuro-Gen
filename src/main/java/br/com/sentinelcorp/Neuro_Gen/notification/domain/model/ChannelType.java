package br.com.sentinelcorp.Neuro_Gen.notification.domain.model;

/**
 * Canal de entrega de notificação (EPIC-03).
 *
 * <p>{@code IN_APP} é o canal base sempre disponível (central in-app, RF-03.7). {@code PUSH} e
 * {@code EMAIL} compõem o fallback de RF-03.3; {@code SMS} é opcional.</p>
 */
public enum ChannelType {
    IN_APP,
    PUSH,
    EMAIL,
    SMS
}
