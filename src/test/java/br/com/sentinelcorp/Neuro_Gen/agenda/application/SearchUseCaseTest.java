package br.com.sentinelcorp.Neuro_Gen.agenda.application;

import br.com.sentinelcorp.Neuro_Gen.agenda.application.result.SearchResultItem;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.Event;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.EventType;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.Priority;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.Task;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.TimeRange;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.port.EventRepository;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.port.TaskRepository;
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

class SearchUseCaseTest {

    private TaskRepository tasks;
    private EventRepository events;
    private SearchUseCase useCase;

    private final UserId owner = UserId.generate();

    @BeforeEach
    void setUp() {
        tasks = mock(TaskRepository.class);
        events = mock(EventRepository.class);
        useCase = new SearchUseCase(tasks, events);

        Task comprarLeite = Task.create(owner, "Comprar leite", "no mercado", Priority.LOW,
                null, null, false, List.of());
        Task estudar = Task.create(owner, "Estudar cálculo", "prova sexta", Priority.HIGH,
                null, null, false, List.of());
        when(tasks.findByOwner(owner)).thenReturn(List.of(comprarLeite, estudar));

        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Event reuniao = Event.create(owner, "Reunião de cálculo", "sala 3",
                new TimeRange(start, start.plus(1, ChronoUnit.HOURS)),
                EventType.APPOINTMENT, null, null, false, List.of());
        when(events.findByOwner(owner)).thenReturn(List.of(reuniao));
    }

    @Test
    void buscaPorTextoCasaTituloEDescricaoEmTarefasEEventos() {
        List<SearchResultItem> results = useCase.search(owner.asString(), "cálculo", null, null);

        assertThat(results).hasSize(2);
        assertThat(results).extracting(SearchResultItem::type)
                .containsExactlyInAnyOrder("TASK", "EVENT");
    }

    @Test
    void buscaSemTextoRetornaTudo() {
        List<SearchResultItem> results = useCase.search(owner.asString(), null, null, null);
        assertThat(results).hasSize(3); // 2 tarefas + 1 evento
    }

    @Test
    void filtroDeStatusOmiteEventos() {
        List<SearchResultItem> results = useCase.search(owner.asString(), "", "PENDING", null);

        assertThat(results).isNotEmpty();
        assertThat(results).allMatch(r -> r.type().equals("TASK"));
        assertThat(results).allMatch(r -> r.status().equals("PENDING"));
    }

    @Test
    void buscaSemCorrespondenciaRetornaVazio() {
        List<SearchResultItem> results = useCase.search(owner.asString(), "inexistente-xyz", null, null);
        assertThat(results).isEmpty();
    }
}
