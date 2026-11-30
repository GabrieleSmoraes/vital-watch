package api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import api.dto.AlertaRequestDTO;
import api.dto.AlertaResponseDTO;
import api.dto.ErroDTO;
import api.service.AlertaService;

// CAMADA: Controller
// RESPONSABILIDADE: receber as requisições de /alertas: a família consulta os
//                   alertas, encerra cada um e exclui os encerrados. As regras R4
//                   e R6 não estão aqui: ficam no AlertaService.
// ROTAS ATENDIDAS: GET /alertas, GET /alertas/{id}, PUT /alertas/{id}/encerrar
//                  e DELETE /alertas/{id}.
// SITUAÇÃO: implementada.
@Tag(name = "Alertas", description = "Alertas gerados pelas medições fora dos limites, com as regras R4 e R6")
@RestController
@RequestMapping("/alertas")
public class AlertaController {

    private final AlertaService service;

    public AlertaController(AlertaService service) {
        this.service = service;
    }

    @Operation(summary = "Lista os alertas",
            description = "Paginado, do mais novo para o mais antigo. Filtros opcionais: idoso, tipo e se está encerrado.")
    @ApiResponse(responseCode = "200", description = "Página de alertas (pode vir vazia)")
    @ApiResponse(responseCode = "400", description = "Filtro em formato errado ou ordenação inválida",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping
    public Page<AlertaResponseDTO> listar(
            @Parameter(description = "Só os alertas deste idoso", example = "1")
            @RequestParam(required = false) Long idosoId,
            @Parameter(description = "ALTO ou BAIXO", example = "ALTO")
            @RequestParam(required = false) String tipo,
            @Parameter(description = "true = só encerrados, false = só abertos", example = "false")
            @RequestParam(required = false) Boolean encerrado,
            @ParameterObject @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return service.listar(idosoId, tipo, encerrado, pageable);
    }

    @Operation(summary = "Busca um alerta pelo id")
    @ApiResponse(responseCode = "200", description = "Alerta encontrado")
    @ApiResponse(responseCode = "404", description = "Não existe alerta com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping("/{id}")
    public AlertaResponseDTO buscarPorId(@Parameter(description = "Id do alerta", example = "1") @PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @Operation(summary = "Encerra um alerta",
            description = "R4: é preciso informar o que foi feito, e um alerta encerrado não pode ser encerrado de novo.")
    @ApiResponse(responseCode = "200", description = "Alerta encerrado")
    @ApiResponse(responseCode = "400", description = "Faltou dizer o que foi feito, ou o alerta já estava encerrado (R4)",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe alerta com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @PutMapping("/{id}/encerrar")
    public AlertaResponseDTO encerrar(@Parameter(description = "Id do alerta", example = "1") @PathVariable Long id,
                                      @Valid @RequestBody AlertaRequestDTO dto) {
        return service.encerrar(id, dto);
    }

    @Operation(summary = "Exclui um alerta", description = "R6: só alerta encerrado pode ser excluído.")
    @ApiResponse(responseCode = "204", description = "Alerta excluído")
    @ApiResponse(responseCode = "400", description = "O alerta ainda está aberto (R6)",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe alerta com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@Parameter(description = "Id do alerta", example = "1") @PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
