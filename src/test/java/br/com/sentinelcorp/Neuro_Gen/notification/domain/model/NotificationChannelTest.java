package br.com.sentinelcorp.Neuro_Gen.notification.domain.model;

import br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ValidationException;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationChannelTest {

    private final UserId user = UserId.generate();

    @Test
    void semJanelaDeSilencioNuncaSilencia() {
        NotificationChannel c = NotificationChannel.create(user, ChannelType.PUSH, "token", null, null);
        assertThat(c.hasQuietWindow()).isFalse();
        assertThat(c.isSilencedAt(LocalTime.of(3, 0))).isFalse();
    }

    @Test
    void janelaNoMesmoDiaSilenciaApenasDentroDoIntervalo() {
        NotificationChannel c = NotificationChannel.create(user, ChannelType.PUSH, "token",
                LocalTime.of(13, 0), LocalTime.of(14, 0));
        assertThat(c.isSilencedAt(LocalTime.of(13, 30))).isTrue();
        assertThat(c.isSilencedAt(LocalTime.of(13, 0))).isTrue();   // início inclusivo
        assertThat(c.isSilencedAt(LocalTime.of(14, 0))).isFalse();  // fim exclusivo
        assertThat(c.isSilencedAt(LocalTime.of(12, 59))).isFalse();
    }

    @Test
    void janelaQueCruzaMeiaNoiteSilenciaAntesEDepoisDaMeiaNoite() {
        NotificationChannel c = NotificationChannel.create(user, ChannelType.PUSH, "token",
                LocalTime.of(22, 0), LocalTime.of(7, 0));
        assertThat(c.isSilencedAt(LocalTime.of(23, 30))).isTrue();  // antes da meia-noite
        assertThat(c.isSilencedAt(LocalTime.of(3, 0))).isTrue();    // depois da meia-noite
        assertThat(c.isSilencedAt(LocalTime.of(22, 0))).isTrue();   // início inclusivo
        assertThat(c.isSilencedAt(LocalTime.of(7, 0))).isFalse();   // fim exclusivo
        assertThat(c.isSilencedAt(LocalTime.of(12, 0))).isFalse();  // meio do dia
    }

    @Test
    void janelaComApenasUmLimiteEhInvalida() {
        assertThatThrownBy(() -> NotificationChannel.create(user, ChannelType.PUSH, "token",
                LocalTime.of(22, 0), null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void janelaComInicioIgualAoFimEhInvalida() {
        assertThatThrownBy(() -> NotificationChannel.create(user, ChannelType.PUSH, "token",
                LocalTime.of(22, 0), LocalTime.of(22, 0)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void setQuietWindowAtualizaOsLimites() {
        NotificationChannel c = NotificationChannel.create(user, ChannelType.EMAIL, "a@b.com", null, null);
        c.setQuietWindow(LocalTime.of(0, 0), LocalTime.of(6, 0));
        assertThat(c.hasQuietWindow()).isTrue();
        assertThat(c.isSilencedAt(LocalTime.of(5, 0))).isTrue();
    }
}
