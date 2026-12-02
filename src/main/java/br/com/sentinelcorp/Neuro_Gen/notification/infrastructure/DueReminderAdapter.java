package br.com.sentinelcorp.Neuro_Gen.notification.infrastructure;

import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.Reminder;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.ReminderStatus;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.ReminderTrigger;
import br.com.sentinelcorp.Neuro_Gen.agenda.infrastructure.persistence.EventJpaRepository;
import br.com.sentinelcorp.Neuro_Gen.agenda.infrastructure.persistence.ReminderEntity;
import br.com.sentinelcorp.Neuro_Gen.agenda.infrastructure.persistence.ReminderJpaRepository;
import br.com.sentinelcorp.Neuro_Gen.agenda.infrastructure.persistence.TaskJpaRepository;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminder;
import br.com.sentinelcorp.Neuro_Gen.notification.domain.port.DueReminderPort;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador que expõe os lembretes vencidos da agenda ao motor de notificações. Resolve o dono e o
 * título a partir do evento ou tarefa associado e devolve o avanço de estado do nudge (RF-03.2).
 */
@Component
public class DueReminderAdapter implements DueReminderPort {

    private static final List<String> DISPATCHABLE = List.of(
            ReminderStatus.SCHEDULED.name(), ReminderStatus.SENT.name());

    private final ReminderJpaRepository reminders;
    private final EventJpaRepository events;
    private final TaskJpaRepository tasks;

    public DueReminderAdapter(ReminderJpaRepository reminders, EventJpaRepository events,
                              TaskJpaRepository tasks) {
        this.reminders = reminders;
        this.events = events;
        this.tasks = tasks;
    }

    @Override
    public List<DueReminder> findDue(Instant now) {
        List<ReminderEntity> due = reminders.findByStatusInAndNextFireAtLessThanEqual(DISPATCHABLE, now);
        List<DueReminder> result = new ArrayList<>(due.size());
        for (ReminderEntity r : due) {
            resolveOwnerAndTitle(r).ifPresent(ot ->
                    result.add(new DueReminder(r.getId(), ot.userId(), ot.title(), false)));
        }
        return result;
    }

    @Override
    public void markSent(UUID reminderId) {
        reminders.findById(reminderId).ifPresent(entity -> {
            Reminder domain = toDomain(entity);
            domain.markSent();
            apply(entity, domain);
            reminders.save(entity);
        });
    }

    @Override
    public void markConfirmed(UUID reminderId, Instant confirmedAt) {
        reminders.findById(reminderId).ifPresent(entity -> {
            Reminder domain = toDomain(entity);
            domain.confirm(confirmedAt);
            apply(entity, domain);
            reminders.save(entity);
        });
    }

    private Optional<OwnerTitle> resolveOwnerAndTitle(ReminderEntity r) {
        if (r.getEventId() != null) {
            return events.findById(r.getEventId())
                    .map(e -> new OwnerTitle(new UserId(e.getOwnerId()), e.getTitle()));
        }
        if (r.getTaskId() != null) {
            return tasks.findById(r.getTaskId())
                    .map(t -> new OwnerTitle(new UserId(t.getOwnerId()), t.getTitle()));
        }
        return Optional.empty();
    }

    private static Reminder toDomain(ReminderEntity e) {
        return new Reminder(
                e.getId(),
                new ReminderTrigger(e.getMinutesBefore()),
                e.isPersistent(),
                e.getRepeatIntervalMin() == null ? 0 : e.getRepeatIntervalMin(),
                e.getMaxRepetitions() == null ? 0 : e.getMaxRepetitions(),
                e.getCurrentRepetitions(),
                ReminderStatus.valueOf(e.getStatus()),
                e.getNextFireAt(),
                e.getConfirmationAt());
    }

    private static void apply(ReminderEntity e, Reminder r) {
        e.setStatus(r.status().name());
        e.setCurrentRepetitions(r.currentRepetitions());
        e.setNextFireAt(r.nextFireAt());
        e.setConfirmationAt(r.confirmedAt());
    }

    private record OwnerTitle(UserId userId, String title) {
    }
}
