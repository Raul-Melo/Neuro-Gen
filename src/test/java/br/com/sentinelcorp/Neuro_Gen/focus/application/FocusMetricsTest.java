package br.com.sentinelcorp.Neuro_Gen.focus.application;

import br.com.sentinelcorp.Neuro_Gen.focus.domain.model.FocusSession;
import br.com.sentinelcorp.Neuro_Gen.focus.domain.model.FocusSessionId;
import br.com.sentinelcorp.Neuro_Gen.focus.domain.model.SessionStatus;
import br.com.sentinelcorp.Neuro_Gen.focus.domain.port.FocusSessionRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.application.DomainEventPublisher;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.AuditMetadata;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FocusMetricsTest {

    private FocusSessionRepository sessions;
    private FocusUseCase useCase;

    private final UserId user = UserId.generate();

    @BeforeEach
    void setUp() {
        sessions = mock(FocusSessionRepository.class);
        useCase = new FocusUseCase(sessions, mock(DomainEventPublisher.class));
    }

    @Test
    void metricsSomaApenasSessoesConcluidas() {
        Instant end = Instant.now();
        FocusSession completed25 = session(end.minus(25, ChronoUnit.MINUTES), end, SessionStatus.COMPLETED);
        FocusSession completed35 = session(end.minus(35, ChronoUnit.MINUTES), end, SessionStatus.COMPLETED);
        FocusSession cancelled = session(end.minus(10, ChronoUnit.MINUTES), end, SessionStatus.CANCELLED);
        when(sessions.findByUserIdAndPeriod(any(), any(), any()))
                .thenReturn(List.of(completed25, completed35, cancelled));

        FocusMetricsResult result = useCase.metrics(user.asString(),
                end.minus(1, ChronoUnit.DAYS), end);

        assertThat(result.completedSessions()).isEqualTo(2);
        assertThat(result.effectiveFocusMinutes()).isEqualTo(60); // 25 + 35
        assertThat(result.averageSessionMinutes()).isEqualTo(30);
    }

    @Test
    void metricsRetornaZeroQuandoNaoHaSessoesConcluidas() {
        when(sessions.findByUserIdAndPeriod(any(), any(), any())).thenReturn(List.of());
        FocusMetricsResult result = useCase.metrics(user.asString(),
                Instant.now().minus(1, ChronoUnit.DAYS), Instant.now());
        assertThat(result.completedSessions()).isZero();
        assertThat(result.effectiveFocusMinutes()).isZero();
        assertThat(result.averageSessionMinutes()).isZero();
    }

    private FocusSession session(Instant startedAt, Instant endedAt, SessionStatus status) {
        return FocusSession.reconstitute(FocusSessionId.generate(), user, null, 25, 5,
                startedAt, endedAt, status, List.of(), AuditMetadata.createNow(user.asString()));
    }
}
