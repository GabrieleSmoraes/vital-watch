package api.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "O tempo agora no lugar onde o idoso está, vindo do Open-Meteo")
public record ClimaDTO(

        @Schema(description = "Temperatura, em °C", example = "31.4")
        Double temperatura,

        @Schema(description = "Sensação térmica, em °C", example = "34.2")
        Double sensacaoTermica,

        @Schema(description = "Umidade do ar, em %", example = "62")
        Integer umidade,

        @Schema(description = "Como está o tempo", example = "Céu limpo")
        String descricao,

        @Schema(description = "Horário da leitura do Open-Meteo, no fuso do lugar", example = "2026-11-30T14:15:00")
        LocalDateTime dataHora
) {
}
