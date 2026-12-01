package br.com.sentinelcorp.Neuro_Gen.emotional.application;

import br.com.sentinelcorp.Neuro_Gen.emotional.domain.model.EnergyLevel;
import br.com.sentinelcorp.Neuro_Gen.emotional.domain.model.MoodCheckIn;
import br.com.sentinelcorp.Neuro_Gen.emotional.domain.model.MoodScore;
import br.com.sentinelcorp.Neuro_Gen.emotional.domain.port.JournalEntryRepository;
import br.com.sentinelcorp.Neuro_Gen.emotional.domain.port.MoodCheckInRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.application.SupportAccessPolicy;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EmotionalExportTest {

    private MoodCheckInRepository checkIns;
    private EmotionalUseCase useCase;

    private final UserId user = UserId.generate();

    @BeforeEach
    void setUp() {
        checkIns = mock(MoodCheckInRepository.class);
        useCase = new EmotionalUseCase(checkIns, mock(JournalEntryRepository.class),
                mock(SupportAccessPolicy.class));
    }

    @Test
    void exportGeraCabecalhoCsvEUmaLinhaPorCheckIn() {
        MoodCheckIn c = MoodCheckIn.record(user, new MoodScore(4), new EnergyLevel(3), "dia tranquilo");
        when(checkIns.findByUserAndPeriod(any(), any(), any())).thenReturn(List.of(c));

        String csv = useCase.exportCheckInsCsv(user.asString(), 90);

        String[] lines = csv.strip().split("\n");
        assertThat(lines[0]).isEqualTo("data,hora,humor,energia,nivel,notas");
        assertThat(lines).hasSize(2);
        assertThat(lines[1]).contains(",4,3,");
        assertThat(lines[1]).contains("\"dia tranquilo\"");
    }

    @Test
    void exportEscapaAspasNasNotas() {
        MoodCheckIn c = MoodCheckIn.record(user, new MoodScore(2), new EnergyLevel(2), "disse \"oi\"");
        when(checkIns.findByUserAndPeriod(any(), any(), any())).thenReturn(List.of(c));

        String csv = useCase.exportCheckInsCsv(user.asString(), 30);

        assertThat(csv).contains("\"disse \"\"oi\"\"\"");
    }

    @Test
    void exportSemCheckInsRetornaApenasCabecalho() {
        when(checkIns.findByUserAndPeriod(any(), any(), any())).thenReturn(List.of());
        String csv = useCase.exportCheckInsCsv(user.asString(), 30);
        assertThat(csv.strip()).isEqualTo("data,hora,humor,energia,nivel,notas");
    }
}
