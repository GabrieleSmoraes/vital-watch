package api.controller;

import java.time.LocalDateTime;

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
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import api.dto.ErroDTO;
import api.dto.MedicaoRequestDTO;
import api.dto.MedicaoResponseDTO;
import api.service.MedicaoService;

// CAMADA: Controller
// RESPONSABILIDADE: receber as medições enviadas pelo relógio e o histórico que a
//                   família consulta. As regras ficam no MedicaoService.
// ROTAS ATENDIDAS: POST, GET, PUT e DELETE de /medicoes.
// SITUAÇÃO: implementada.
@Tag(name = "Medições", description = "Batimentos enviados pelo relógio, com as regras R1, R2, R3 e R6")
@RestController
@RequestMapping("/medicoes")
public class MedicaoController {

    private final MedicaoService service;

    public MedicaoController(MedicaoService service) {
        this.service = service;
    }

    // @Valid confere o formato; as regras de negócio quem confere é o Service.
    @Operation(summary = "Registra uma medição",
            description = "R1: fora dos limites do idoso, gera um alerta. "
                    + "R2: em exercício, o limite alto é 220 menos a idade. "
                    + "R3: a mesma medição (idoso, data e hora) não entra duas vezes.")
    @ApiResponse(responseCode = "201", description = "Medição registrada. gerouAlerta diz se ela gerou alerta")
    @ApiResponse(responseCode = "400", description = "Campo inválido ou regra R3 violada",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe idoso com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @PostMapping
    public ResponseEntity<MedicaoResponseDTO> criar(@Valid @RequestBody MedicaoRequestDTO dto) {
        MedicaoResponseDTO criada = service.criar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @Operation(summary = "Lista as medições",
            description = "Histórico paginado, da mais recente para a mais antiga. Filtros opcionais: idoso e período.")
    @ApiResponse(responseCode = "200", description = "Página de medições (pode vir vazia)")
    @ApiResponse(responseCode = "400", description = "Período invertido, data em formato errado ou ordenação inválida",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping
    public Page<MedicaoResponseDTO> listar(
            @Parameter(description = "Só as medições deste idoso", example = "1")
            @RequestParam(required = false) Long idosoId,
            @Parameter(description = "A partir de (yyyy-MM-ddTHH:mm:ss)", example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime de,
            @Parameter(description = "Até (yyyy-MM-ddTHH:mm:ss)", example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime ate,
            @ParameterObject @PageableDefault(size = 10, sort = "dataHoraMedicao", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return service.listar(idosoId, de, ate, pageable);
    }

    @Operation(summary = "Busca uma medição pelo id")
    @ApiResponse(responseCode = "200", description = "Medição encontrada")
    @ApiResponse(responseCode = "404", description = "Não existe medição com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping("/{id}")
    public MedicaoResponseDTO buscarPorId(@Parameter(description = "Id da medição", example = "1") @PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @Operation(summary = "Corrige uma medição",
            description = "R6: medição que gerou alerta não pode ser alterada. As regras R1, R2 e R3 valem de novo.")
    @ApiResponse(responseCode = "200", description = "Medição corrigida")
    @ApiResponse(responseCode = "400", description = "Campo inválido, regra R3 ou R6 violada",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe medição ou idoso com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @PutMapping("/{id}")
    public MedicaoResponseDTO atualizar(@Parameter(description = "Id da medição", example = "1") @PathVariable Long id,
                                        @Valid @RequestBody MedicaoRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    @Operation(summary = "Exclui uma medição", description = "R6: medição que gerou alerta não pode ser excluída.")
    @ApiResponse(responseCode = "204", description = "Medição excluída")
    @ApiResponse(responseCode = "400", description = "A medição gerou alerta (R6)",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe medição com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@Parameter(description = "Id da medição", example = "1") @PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
