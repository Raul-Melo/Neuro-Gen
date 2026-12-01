package br.com.sentinelcorp.Neuro_Gen.notification.application;

import br.com.sentinelcorp.Neuro_Gen.notification.application.result.ChannelResult;
import br.com.sentinelcorp.Neuro_Gen.notification.application.result.NotificationResult;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.exception.NotificationNotFoundException;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationStatus;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminderPort;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationChannelRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationLogRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ForbiddenAccessException;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.ValidationException;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationUseCaseTest {

    private NotificationChannelRepository channels;
    private NotificationLogRepository logs;
    private DueReminderPort reminders;
    private NotificationUseCase useCase;

    private final UserId user = UserId.generate();

    @BeforeEach
    void setUp() {
        channels = mock(NotificationChannelRepository.class);
        logs = mock(NotificationLogRepository.class);
        reminders = mock(DueReminderPort.class);
        when(channels.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(logs.save(any())).thenAnswer(inv -> inv.getArgument(0));
        useCase = new NotificationUseCase(channels, logs, reminders);
    }

    @Test
    void upsertChannelCriaNovoQuandoNaoExiste() {
        when(channels.findByUserAndType(any(), eq(ChannelType.PUSH))).thenReturn(Optional.empty());

        ChannelResult result = useCase.upsertChannel(user.asString(), "PUSH", "fcm-token", "22:00", "07:00");

        assertThat(result.channelType()).isEqualTo("PUSH");
        assertThat(result.silenceStart()).isEqualTo("22:00");
        verify(channels).save(any(NotificationChannel.class));
    }

    @Test
    void upsertChannelRejeitaTipoInvalido() {
        assertThatThrownBy(() -> useCase.upsertChannel(user.asString(), "CARRIER_PIGEON", "x", null, null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void confirmReadConfirmaLogEEncerraNudgeDoLembrete() {
        UUID notifId = UUID.randomUUID();
        UUID reminderId = UUID.randomUUID();
        NotificationLog log = NotificationLog.sent(user, reminderId, ChannelType.IN_APP, "Tarefa");
        // Força id conhecido reconstruindo o log com o id do findById.
        NotificationLog withId = new NotificationLog(notifId, user, reminderId, ChannelType.IN_APP,
                "Tarefa", NotificationStatus.SENT, Instant.now(), Instant.now(), null, null, null);
        when(logs.findById(notifId)).thenReturn(Optional.of(withId));

        NotificationResult result = useCase.confirmRead(user.asString(), notifId.toString(), "android-pixel-7");

        assertThat(result.status()).isEqualTo("CONFIRMED");
        assertThat(result.confirmedOrigin()).isEqualTo("android-pixel-7");
        verify(reminders).markConfirmed(eq(reminderId), any(Instant.class));
        verify(logs).save(any(NotificationLog.class));
    }

    @Test
    void confirmReadNegaNotificacaoDeOutroUsuario() {
        UUID notifId = UUID.randomUUID();
        NotificationLog alheio = new NotificationLog(notifId, UserId.generate(), null, ChannelType.IN_APP,
                "Tarefa", NotificationStatus.SENT, Instant.now(), Instant.now(), null, null, null);
        when(logs.findById(notifId)).thenReturn(Optional.of(alheio));

        assertThatThrownBy(() -> useCase.confirmRead(user.asString(), notifId.toString(), "x"))
                .isInstanceOf(ForbiddenAccessException.class);
        verify(reminders, never()).markConfirmed(any(), any());
    }

    @Test
    void confirmReadLancaNotFoundQuandoInexistente() {
        UUID notifId = UUID.randomUUID();
        when(logs.findById(notifId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.confirmRead(user.asString(), notifId.toString(), "x"))
                .isInstanceOf(NotificationNotFoundException.class);
    }
}
