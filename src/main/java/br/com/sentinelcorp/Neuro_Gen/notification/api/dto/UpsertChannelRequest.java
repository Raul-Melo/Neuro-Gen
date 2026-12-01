package br.com.sentinelcorp.Neuro_Gen.notification.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Criação/atualização de canal de notificação com janela de silêncio opcional (RF-03.8). */
public record UpsertChannelRequest(

        @Schema(description = "Tipo de canal", example = "PUSH",
                allowableValues = {"IN_APP", "PUSH", "EMAIL", "SMS"})
        @NotBlank(message = "O tipo de canal é obrigatório")
        String channelType,

        @Schema(description = "Endpoint de entrega (token FCM/APNs, e-mail, telefone)",
                example = "fcm-token-abc123")
        @NotBlank(message = "O endpoint é obrigatório")
        String endpoint,

        @Schema(description = "Início da janela de silêncio (HH:mm), opcional", example = "22:00")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Use o formato HH:mm")
        String silenceStart,

        @Schema(description = "Fim da janela de silêncio (HH:mm), opcional", example = "07:00")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Use o formato HH:mm")
        String silenceEnd) {
}
