package br.com.sentinelcorp.Neuro_Gen.notification.domain.model;

import br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ValidationException;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;

import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;

/**
 * Canal de notificação de um usuário, com janela de silêncio opcional (RF-03.8).
 *
 * <p>A janela de silêncio suprime notificações <b>não críticas</b> dentro do intervalo
 * {@code [silenceStart, silenceEnd)}. O intervalo pode cruzar a meia-noite (ex: 22:00–07:00),
 * caso tratado por {@link #isSilencedAt(LocalTime)}.</p>
 */
public class NotificationChannel {

    private final UUID id;
    private final UserId userId;
    private final ChannelType type;
    private String endpoint;
    private boolean active;
    private LocalTime silenceStart;
    private LocalTime silenceEnd;

    public NotificationChannel(UUID id, UserId userId, ChannelType type, String endpoint,
                               boolean active, LocalTime silenceStart, LocalTime silenceEnd) {
        this.id = id;
        this.userId = userId;
        this.type = type;
        this.endpoint = endpoint;
        this.active = active;
        validateQuietWindow(silenceStart, silenceEnd);
        this.silenceStart = silenceStart;
        this.silenceEnd = silenceEnd;
    }

    public static NotificationChannel create(UserId userId, ChannelType type, String endpoint,
                                             LocalTime silenceStart, LocalTime silenceEnd) {
        return new NotificationChannel(UUID.randomUUID(), userId, type, endpoint, true,
                silenceStart, silenceEnd);
    }

    private static void validateQuietWindow(LocalTime start, LocalTime end) {
        if ((start == null) != (end == null)) {
            throw new ValidationException(Map.of("silenceWindow",
                    "início e fim da janela de silêncio devem ser ambos informados ou ambos vazios"));
        }
        if (start != null && start.equals(end)) {
            throw new ValidationException(Map.of("silenceWindow",
                    "início e fim da janela de silêncio não podem ser iguais"));
        }
    }

    public void updateEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public void setQuietWindow(LocalTime start, LocalTime end) {
        validateQuietWindow(start, end);
        this.silenceStart = start;
        this.silenceEnd = end;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean hasQuietWindow() {
        return silenceStart != null && silenceEnd != null;
    }

    /**
     * Indica se {@code now} cai dentro da janela de silêncio. Trata janelas que cruzam a meia-noite:
     * para 22:00–07:00, retorna {@code true} entre 22:00–23:59 e 00:00–06:59.
     */
    public boolean isSilencedAt(LocalTime now) {
        if (!hasQuietWindow()) {
            return false;
        }
        if (silenceStart.isBefore(silenceEnd)) {
            // Janela no mesmo dia (ex: 13:00–14:00).
            return !now.isBefore(silenceStart) && now.isBefore(silenceEnd);
        }
        // Janela cruza a meia-noite (ex: 22:00–07:00).
        return !now.isBefore(silenceStart) || now.isBefore(silenceEnd);
    }

    public UUID id() { return id; }
    public UserId userId() { return userId; }
    public ChannelType type() { return type; }
    public String endpoint() { return endpoint; }
    public boolean active() { return active; }
    public LocalTime silenceStart() { return silenceStart; }
    public LocalTime silenceEnd() { return silenceEnd; }
}
