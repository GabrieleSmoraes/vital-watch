package api.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "O idoso, a última medição e os alertas dele junto com o clima de agora, e o risco calculado (R5)")
public record ClimaIdosoDTO(

        @Schema(description = "O idoso")
        IdosoResponseDTO idoso,

        @Schema(description = "A medição mais recente do idoso. Vazia se ele ainda não tem medição")
        MedicaoResponseDTO ultimaMedicao,

        @Schema(description = "Quantos alertas do idoso ainda estão abertos", example = "1")
        Long alertasAbertos,

        @Schema(description = "O tempo agora. Vazio quando o Open-Meteo não respondeu")
        ClimaDTO clima,

        @Schema(description = "BAIXO, MEDIO ou ALTO (R5)", example = "ALTO")
        String risco,

        @Schema(description = "O que a família deve fazer")
        List<String> recomendacoes,

        @Schema(description = "Preenchido só quando o clima não veio", example = "null")
        String aviso
) {
}
