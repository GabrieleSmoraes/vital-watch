package api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import api.dto.ClimaIdosoDTO;
import api.dto.ErroDTO;
import api.service.ClimaService;

@Tag(name = "Clima e risco", description = "Carta C1: junta o clima de agora (Open-Meteo) com os dados do idoso (R5)")
@RestController
public class ClimaController {

    private final ClimaService service;

    public ClimaController(ClimaService service) {
        this.service = service;
    }

    @Operation(summary = "Clima de agora e risco do idoso",
            description = "Consulta o Open-Meteo no lugar informado (padrão: Criciúma) e junta com a última medição e "
                    + "os alertas abertos do idoso. R5: calor ou frio forte junto com alerta aberto = risco ALTO. "
                    + "Se o Open-Meteo não responder, a rota responde do mesmo jeito, sem o clima e com um aviso.")
    @ApiResponse(responseCode = "200", description = "Avaliação do idoso (com ou sem o clima)")
    @ApiResponse(responseCode = "400", description = "Latitude ou longitude fora do planeta",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe idoso com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping("/idosos/{id}/clima")
    public ClimaIdosoDTO avaliar(
            @Parameter(description = "Id do idoso", example = "1") @PathVariable Long id,
            @Parameter(description = "Latitude de onde o idoso está", example = "-28.6775")
            @RequestParam(defaultValue = "-28.6775") double latitude,
            @Parameter(description = "Longitude de onde o idoso está", example = "-49.3697")
            @RequestParam(defaultValue = "-49.3697") double longitude) {
        return service.avaliar(id, latitude, longitude);
    }
}
