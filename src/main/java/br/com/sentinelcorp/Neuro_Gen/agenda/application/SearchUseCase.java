package br.com.sentinelcorp.Neuro_Gen.agenda.application;

import br.com.sentinelcorp.Neuro_Gen.agenda.application.result.SearchResultItem;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.Event;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.model.Task;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.port.EventRepository;
import br.com.sentinelcorp.Neuro_Gen.agenda.domain.port.TaskRepository;
import br.com.sentinelcorp.Neuro_Gen.shared.domain.model.UserId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Busca global por texto sobre tarefas e eventos do usuário, com filtros opcionais por status e
 * categoria (RF-06.4). A correspondência de texto é case-insensitive em título e descrição.
 */
@Service
public class SearchUseCase {

    private final TaskRepository tasks;
    private final EventRepository events;

    public SearchUseCase(TaskRepository tasks, EventRepository events) {
        this.tasks = tasks;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<SearchResultItem> search(String ownerId, String query, String status, String categoryId) {
        UserId owner = UserId.of(ownerId);
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<SearchResultItem> results = new ArrayList<>();

        for (Task t : tasks.findByOwner(owner)) {
            String taskCategory = t.categoryId() == null ? null : t.categoryId().value().toString();
            if (!matchesText(q, t.title(), t.description())) {
                continue;
            }
            if (status != null && !status.isBlank()
                    && !t.status().name().equalsIgnoreCase(status.trim())) {
                continue;
            }
            if (!matchesCategory(categoryId, taskCategory)) {
                continue;
            }
            results.add(new SearchResultItem("TASK", t.id().value().toString(), t.title(),
                    t.status().name(), taskCategory, t.dueDate() == null ? null : t.dueDate().toString()));
        }

        // Filtro por status não se aplica a eventos; se o chamador pediu status, omitimos eventos.
        if (status == null || status.isBlank()) {
            for (Event e : events.findByOwner(owner)) {
                String eventCategory = e.categoryId() == null ? null : e.categoryId().value().toString();
                if (!matchesText(q, e.title(), e.description())) {
                    continue;
                }
                if (!matchesCategory(categoryId, eventCategory)) {
                    continue;
                }
                results.add(new SearchResultItem("EVENT", e.id().value().toString(), e.title(),
                        e.type().name(), eventCategory, e.timeRange().start().toString()));
            }
        }
        return results;
    }

    private static boolean matchesText(String q, String title, String description) {
        if (q.isEmpty()) {
            return true;
        }
        String t = title == null ? "" : title.toLowerCase(Locale.ROOT);
        String d = description == null ? "" : description.toLowerCase(Locale.ROOT);
        return t.contains(q) || d.contains(q);
    }

    private static boolean matchesCategory(String wanted, String actual) {
        return wanted == null || wanted.isBlank() || wanted.equals(actual);
    }
}
