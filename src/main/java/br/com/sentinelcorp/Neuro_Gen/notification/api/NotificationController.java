package br.com.sentinelcorp.Neuro_Gen.notification.api;

import br.com.sentinelcorp.Neuro_Gen.notification.api.dto.ConfirmReadRequest;
import br.com.sentinelcorp.Neuro_Gen.notification.api.dto.UpsertChannelRequest;
import br.com.sentinelcorp.Neuro_Gen.notification.application.NotificationUseCase;
import br.com.sentinelcorp.Neuro_Gen.notification.application.result.ChannelResult;
import br.com.sentinelcorp.Neuro_Gen.notification.application.result.NotificationResult;
import br.com.sentinelcorp.Neuro_Gen.shared.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Central de notificações e configuração de canais (EPIC-03).
 *
 * <p>O disparo dos lembretes é feito pelo motor agendado ({@code ReminderDispatchService}); este
 * controller cobre a visão do usuário: histórico in-app dos últimos 30 dias (RF-03.7), confirmação
 * de leitura com origem (RF-03.4) e configuração de canais + janela de silêncio (RF-03.8).</p>
 */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications — Central e canais",
     description = "Histórico in-app, confirmação de leitura e configuração de canais com janela de silêncio.")
public class NotificationController {

    private final NotificationUseCase notifications;

    public NotificationController(NotificationUseCase notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    @Operation(summary = "Central de notificações (últimos 30 dias)",
               description = "Retorna as notificações do usuário dos últimos 30 dias, mais recentes primeiro (RF-03.7).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de notificações"),
        @ApiResponse(responseCode = "401", description = "Token JWT ausente ou expirado")
    })
    public List<NotificationResult> history() {
        return notifications.history(CurrentUser.requireId().asString());
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirma a leitura de uma notificação",
               description = "Registra timestamp e origem (RF-03.4); encerra o nudge do lembrete associado (RF-03.2).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Notificação confirmada"),
        @ApiResponse(responseCode = "401", description = "Token JWT ausente ou expirado"),
        @ApiResponse(responseCode = "403", description = "Notificação não pertence ao usuário"),
        @ApiResponse(responseCode = "404", description = "Notificação não encontrada")
    })
    public NotificationResult confirm(
            @Parameter(description = "ID UUID da notificação", required = true) @PathVariable String id,
            @RequestBody(required = false) ConfirmReadRequest req) {
        String origin = req == null ? null : req.origin();
        return notifications.confirmRead(CurrentUser.requireId().asString(), id, origin);
    }

    @GetMapping("/channels")
    @Operation(summary = "Lista os canais de notificação do usuário")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de canais"),
        @ApiResponse(responseCode = "401", description = "Token JWT ausente ou expirado")
    })
    public List<ChannelResult> channels() {
        return notifications.listChannels(CurrentUser.requireId().asString());
    }

    @PutMapping("/channels")
    @Operation(summary = "Cria ou atualiza um canal de notificação",
               description = "Define endpoint e janela de silêncio (RF-03.8). Um canal por tipo por usuário.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Canal criado/atualizado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos"),
        @ApiResponse(responseCode = "401", description = "Token JWT ausente ou expirado")
    })
    public ChannelResult upsertChannel(@Valid @RequestBody UpsertChannelRequest req) {
        return notifications.upsertChannel(CurrentUser.requireId().asString(),
                req.channelType(), req.endpoint(), req.silenceStart(), req.silenceEnd());
    }
}
