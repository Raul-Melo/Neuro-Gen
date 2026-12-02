package br.com.sentinelcorp.Neuro_Gen.notification.application;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationStatus;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminder;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminderPort;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationChannelRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationLogRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationSender;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReminderDispatchServiceTest {

    private DueReminderPort reminders;
    private NotificationChannelRepository channels;
    private NotificationLogRepository logs;
    private NotificationSender sender;
    private ReminderDispatchService service;

    private final UserId user = UserId.generate();
    private final UUID reminderId = UUID.randomUUID();
    // 2026-01-01T03:00:00Z → LocalTime 03:00 em UTC
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T03:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        reminders = mock(DueReminderPort.class);
        channels = mock(NotificationChannelRepository.class);
        logs = mock(NotificationLogRepository.class);
        sender = mock(NotificationSender.class);
        when(logs.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(sender.send(any(), any(), any(), any())).thenReturn(true);
        service = new ReminderDispatchService(reminders, channels, logs, sender, clock);
    }

    @Test
    void semCanalConfiguradoRegistraInAppEAvancaOLembrete() {
        when(reminders.findDue(clock.instant()))
                .thenReturn(List.of(new DueReminder(reminderId, user, "Tomar remédio", false)));
        when(channels.findByUser(user)).thenReturn(List.of());

        int processed = service.runOnce();

        assertThat(processed).isEqualTo(1);
        verify(sender, never()).send(any(), any(), any(), any());
        NotificationLog saved = captureSavedLog();
        assertThat(saved.channelType()).isEqualTo(ChannelType.IN_APP);
        assertThat(saved.status()).isEqualTo(NotificationStatus.SENT);
        verify(reminders).markSent(reminderId);
    }

    @Test
    void comCanalPushAtivoEntregaPeloTransporte() {
        NotificationChannel push = NotificationChannel.create(user, ChannelType.PUSH, "fcm-token", null, null);
        when(reminders.findDue(clock.instant()))
                .thenReturn(List.of(new DueReminder(reminderId, user, "Reunião", false)));
        when(channels.findByUser(user)).thenReturn(List.of(push));

        service.runOnce();

        verify(sender).send(eq(user), eq(ChannelType.PUSH), eq("fcm-token"), eq("Reunião"));
        assertThat(captureSavedLog().status()).isEqualTo(NotificationStatus.SENT);
        verify(reminders).markSent(reminderId);
    }

    @Test
    void itemNaoCriticoDentroDaJanelaDeSilencioEhRetido() {
        // Janela 22:00–07:00 cobre 03:00 (horário fixo do clock).
        NotificationChannel push = NotificationChannel.create(user, ChannelType.PUSH, "fcm-token",
                LocalTime.of(22, 0), LocalTime.of(7, 0));
        when(reminders.findDue(clock.instant()))
                .thenReturn(List.of(new DueReminder(reminderId, user, "Tarefa trivial", false)));
        when(channels.findByUser(user)).thenReturn(List.of(push));

        service.runOnce();

        verify(sender, never()).send(any(), any(), any(), any());
        assertThat(captureSavedLog().status()).isEqualTo(NotificationStatus.SUPPRESSED);
        // Mesmo suprimido, o lembrete avança para não ficar preso no ciclo.
        verify(reminders).markSent(reminderId);
    }

    @Test
    void itemCriticoIgnoraAJanelaDeSilencio() {
        NotificationChannel push = NotificationChannel.create(user, ChannelType.PUSH, "fcm-token",
                LocalTime.of(22, 0), LocalTime.of(7, 0));
        when(reminders.findDue(clock.instant()))
                .thenReturn(List.of(new DueReminder(reminderId, user, "Medicação", true)));
        when(channels.findByUser(user)).thenReturn(List.of(push));

        service.runOnce();

        verify(sender).send(any(), any(), any(), anyString());
        assertThat(captureSavedLog().status()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void canalInativoCaiParaInApp() {
        NotificationChannel push = NotificationChannel.create(user, ChannelType.PUSH, "fcm-token", null, null);
        push.deactivate();
        when(reminders.findDue(clock.instant()))
                .thenReturn(List.of(new DueReminder(reminderId, user, "Evento", false)));
        when(channels.findByUser(user)).thenReturn(List.of(push));

        service.runOnce();

        verify(sender, never()).send(any(), any(), any(), any());
        assertThat(captureSavedLog().channelType()).isEqualTo(ChannelType.IN_APP);
    }

    private NotificationLog captureSavedLog() {
        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(logs).save(captor.capture());
        return captor.getValue();
    }
}
