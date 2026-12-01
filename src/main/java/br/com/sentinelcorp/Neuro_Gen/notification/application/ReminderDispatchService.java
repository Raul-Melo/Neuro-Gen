package br.com.sentinelcorp.Neuro_Gen.notification.application;

import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.ChannelType;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationChannel;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.model.NotificationLog;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminder;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminderPort;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationChannelRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationLogRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.NotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Motor de disparo de lembretes (EPIC-03). Varre periodicamente os lembretes vencidos e os entrega
 * pelo canal configurado do usuário, respeitando a janela de silêncio para itens não críticos
 * (RF-03.8), registrando cada entrega na central in-app (RF-03.7) e avançando o nudge (RF-03.2).
 *
 * <p>Idempotente por ciclo: cada lembrete é avançado via {@link DueReminderPort#markSent} após o
 * disparo, de modo que o próximo {@code nextFireAt} saia da janela de varredura até o próximo nudge.</p>
 */
@Service
public class ReminderDispatchService {

    private static final Logger log = LoggerFactory.getLogger(ReminderDispatchService.class);

    private final DueReminderPort reminders;
    private final NotificationChannelRepository channels;
    private final NotificationLogRepository logs;
    private final NotificationSender sender;
    private final Clock clock;

    public ReminderDispatchService(DueReminderPort reminders, NotificationChannelRepository channels,
                                   NotificationLogRepository logs, NotificationSender sender, Clock clock) {
        this.reminders = reminders;
        this.channels = channels;
        this.logs = logs;
        this.sender = sender;
        this.clock = clock;
    }

    /**
     * Varredura agendada. Intervalo configurável via {@code neurogen.notifications.dispatch-interval-ms}
     * (padrão 60s). Protegida de exceções para que uma falha num ciclo não derrube o scheduler.
     */
    @Scheduled(fixedDelayString = "${neurogen.notifications.dispatch-interval-ms:60000}")
    public void dispatchDueReminders() {
        try {
            int count = runOnce();
            if (count > 0) {
                log.debug("Ciclo de notificações: {} lembrete(s) processado(s)", count);
            }
        } catch (Exception ex) {
            log.warn("Falha no ciclo de disparo de notificações: {}", ex.getMessage());
        }
    }

    /** Executa uma varredura e retorna quantos lembretes foram processados. Visível para testes. */
    @Transactional
    public int runOnce() {
        Instant now = clock.instant();
        List<DueReminder> due = reminders.findDue(now);
        for (DueReminder reminder : due) {
            dispatchOne(reminder, now);
        }
        return due.size();
    }

    private void dispatchOne(DueReminder reminder, Instant now) {
        Optional<NotificationChannel> channel = channels.findByUser(reminder.userId()).stream()
                .filter(NotificationChannel::active)
                .filter(c -> c.type() != ChannelType.IN_APP)
                .findFirst();

        ChannelType channelType = channel.map(NotificationChannel::type).orElse(ChannelType.IN_APP);

        boolean silenced = !reminder.critical()
                && channel.map(c -> c.isSilencedAt(LocalTime.now(clock))).orElse(false);

        if (silenced) {
            logs.save(NotificationLog.suppressed(reminder.userId(), reminder.reminderId(),
                    channelType, reminder.title()));
            reminders.markSent(reminder.reminderId());
            return;
        }

        boolean delivered = channel
                .map(c -> sender.send(reminder.userId(), c.type(), c.endpoint(), reminder.title()))
                .orElse(true); // IN_APP é sempre "entregue" na central

        if (delivered) {
            logs.save(NotificationLog.sent(reminder.userId(), reminder.reminderId(),
                    channelType, reminder.title()));
        } else {
            logs.save(NotificationLog.failed(reminder.userId(), reminder.reminderId(),
                    channelType, reminder.title(), "Transporte recusou a entrega"));
        }
        reminders.markSent(reminder.reminderId());
    }
}
