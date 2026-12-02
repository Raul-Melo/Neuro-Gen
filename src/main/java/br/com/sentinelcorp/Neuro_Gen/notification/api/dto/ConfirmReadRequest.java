package br.com.sentinelcorp.Neuro_Gen.notification.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Confirmação de leitura com origem (dispositivo) — RF-03.4. */
public record ConfirmReadRequest(

        @Schema(description = "Origem/dispositivo que confirmou a leitura", example = "android-pixel-7")
        String origin) {
}
