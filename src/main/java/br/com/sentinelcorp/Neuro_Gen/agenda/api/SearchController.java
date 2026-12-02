package br.com.sentinelcorp.Neuro_Gen.agenda.api;

import br.com.sentinelcorp.Neuro_Gen.agenda.application.SearchUseCase;
import br.com.sentinelcorp.Neuro_Gen.agenda.application.result.SearchResultItem;
import br.com.sentinelcorp.Neuro_Gen.shared.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Busca global (RF-06.4) sobre tarefas e eventos do usuário autenticado.
 */
@RestController
@RequestMapping("/api/v1/search")
@Tag(name = "Search — Busca global",
     description = "Busca por texto em tarefas e eventos, com filtros opcionais por status e categoria.")
public class SearchController {

    private final SearchUseCase search;

    public SearchController(SearchUseCase search) {
        this.search = search;
    }

    @GetMapping
    @Operation(summary = "Busca tarefas e eventos por texto",
               description = "Correspondência case-insensitive em título e descrição. Filtros opcionais: "
                           + "`status` (apenas tarefas) e `categoryId`. O filtro de status omite eventos.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Itens que casaram com a busca"),
        @ApiResponse(responseCode = "401", description = "Token JWT ausente ou expirado")
    })
    public List<SearchResultItem> search(
            @Parameter(description = "Texto a buscar (vazio retorna todos os itens, sujeito aos filtros)")
            @RequestParam(required = false) String q,
            @Parameter(description = "Filtra tarefas por status (ex: PENDING, DONE)")
            @RequestParam(required = false) String status,
            @Parameter(description = "Filtra por categoria (UUID)")
            @RequestParam(required = false) String categoryId) {
        return search.search(CurrentUser.requireId().asString(), q, status, categoryId);
    }
}
