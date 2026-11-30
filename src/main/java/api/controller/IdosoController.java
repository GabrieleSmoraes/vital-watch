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
import org.springframework.data.web.PageableDefault;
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
import api.dto.IdosoRequestDTO;
import api.dto.IdosoResponseDTO;
import api.service.IdosoService;

// CAMADA: Controller
// RESPONSABILIDADE: receber as requisições de /idosos, validar o DTO de entrada e
//                   devolver o status certo. Não tem regra de negócio.
// ROTAS ATENDIDAS: POST, GET, PUT e DELETE de /idosos.
// SITUAÇÃO: implementada.
@Tag(name = "Idosos", description = "Cadastro e consulta dos idosos acompanhados")
@RestController
@RequestMapping("/idosos")
public class IdosoController {

    private final IdosoService service;

    public IdosoController(IdosoService service) {
        this.service = service;
    }

    @Operation(summary = "Cadastra um idoso", description = "Sem limites informados, usa 60 e 100 (R1).")
    @ApiResponse(responseCode = "201", description = "Idoso cadastrado")
    @ApiResponse(responseCode = "400", description = "Campo inválido ou regra R1 violada",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @PostMapping
    public ResponseEntity<IdosoResponseDTO> criar(@Valid @RequestBody IdosoRequestDTO dto) {
        IdosoResponseDTO criado = service.criar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @Operation(summary = "Lista os idosos", description = "Paginado (page, size, sort) e com filtro opcional por nome.")
    @ApiResponse(responseCode = "200", description = "Página de idosos (pode vir vazia)")
    @ApiResponse(responseCode = "400", description = "Campo de ordenação que não existe",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping
    public Page<IdosoResponseDTO> listar(
            @Parameter(description = "Parte do nome, sem diferenciar maiúscula", example = "maria")
            @RequestParam(required = false) String nome,
            @ParameterObject @PageableDefault(size = 10, sort = "nome") Pageable pageable) {
        return service.listar(nome, pageable);
    }

    @Operation(summary = "Busca um idoso pelo id")
    @ApiResponse(responseCode = "200", description = "Idoso encontrado")
    @ApiResponse(responseCode = "404", description = "Não existe idoso com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @GetMapping("/{id}")
    public IdosoResponseDTO buscarPorId(@Parameter(description = "Id do idoso", example = "1") @PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @Operation(summary = "Altera um idoso", description = "Mesmo corpo do cadastro. Sem limites, volta para 60 e 100 (R1).")
    @ApiResponse(responseCode = "200", description = "Idoso alterado")
    @ApiResponse(responseCode = "400", description = "Campo inválido ou regra R1 violada",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe idoso com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @PutMapping("/{id}")
    public IdosoResponseDTO atualizar(@Parameter(description = "Id do idoso", example = "1") @PathVariable Long id,
                                      @Valid @RequestBody IdosoRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    @Operation(summary = "Exclui um idoso", description = "R6: idoso que já tem medição não pode ser excluído.")
    @ApiResponse(responseCode = "204", description = "Idoso excluído")
    @ApiResponse(responseCode = "400", description = "O idoso já tem medições (R6)",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @ApiResponse(responseCode = "404", description = "Não existe idoso com esse id",
            content = @Content(schema = @Schema(implementation = ErroDTO.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@Parameter(description = "Id do idoso", example = "1") @PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
