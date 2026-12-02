package br.com.sentinelcorp.Neuro_Gen.agenda.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ReminderJpaRepository extends JpaRepository<ReminderEntity, UUID> {

    List<ReminderEntity> findByEventId(UUID eventId);

    List<ReminderEntity> findByTaskId(UUID taskId);

    /** Lembretes vencidos e ainda disparáveis — consumidos pelo motor de notificações (EPIC-03). */
    List<ReminderEntity> findByStatusInAndNextFireAtLessThanEqual(List<String> statuses, Instant now);

    void deleteByEventId(UUID eventId);

    void deleteByTaskId(UUID taskId);
}
