package api.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import api.dto.AlertaRequestDTO;
import api.dto.AlertaResponseDTO;
import api.mapper.AlertaMapper;
import api.messaging.AlertaEventoPublisher;
import api.model.Alerta;
import api.model.Medicao;
import api.repository.AlertaRepository;

// CAMADA: Service
// RESPONSABILIDADE: criar os alertas (chamado pelo MedicaoService, R1 e R2) e
//                   publicar "alerta gerado" na fila, listar, buscar, encerrar
//                   com o que foi feito e excluir.
// REGRAS: R4 (alerta encerrado não pode ser encerrado de novo) e
//         R6 (alerta aberto não pode ser excluído).
// ROTAS ATENDIDAS: GET /alertas, GET /alertas/{id}, PUT /alertas/{id}/encerrar
//                  e DELETE /alertas/{id}.
// SITUAÇÃO: implementada.
@Service
public class AlertaService {

    private final AlertaRepository repository;
    private final AlertaMapper mapper;
    private final AlertaEventoPublisher publisher;

    public AlertaService(AlertaRepository repository, AlertaMapper mapper, AlertaEventoPublisher publisher) {
        this.repository = repository;
        this.mapper = mapper;
        this.publisher = publisher;
    }

    // Não tem rota: o alerta nasce da medição. Depois de gravar, avisa a fila
    // (carta bônus) e não espera o aviso à família ficar pronto.
    public Alerta criar(Medicao medicao, String tipo, Integer limite) {
        Alerta alerta = repository.save(new Alerta(medicao, tipo, limite));
        publisher.publicarAlertaGerado(alerta);
        return alerta;
    }

    public boolean existeParaMedicao(Long medicaoId) {
        return repository.existsByMedicaoId(medicaoId);
    }

    public Page<AlertaResponseDTO> listar(Long idosoId, String tipo, Boolean encerrado, Pageable pageable) {
        String tipoFiltro = (tipo == null || tipo.isBlank()) ? null : tipo.trim().toUpperCase();
        return repository.buscar(idosoId, tipoFiltro, encerrado, pageable).map(mapper::toResponse);
    }

    public AlertaResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(buscarAlerta(id));
    }

    // @Transactional: no fim do método, o Hibernate grava sozinho o que mudou no alerta.
    @Transactional
    public AlertaResponseDTO encerrar(Long id, AlertaRequestDTO dto) {
        Alerta alerta = buscarAlerta(id);

        // R4: um alerta encerrado não pode ser encerrado de novo.
        if (alerta.estaEncerrado()) {
            throw new RegraDeNegocioException("R4: o alerta " + id + " já foi encerrado");
        }

        // A data do encerramento quem decide é a API, não o cliente.
        alerta.encerrar(dto.providencia(), LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        return mapper.toResponse(alerta);
    }

    @Transactional
    public void excluir(Long id) {
        Alerta alerta = buscarAlerta(id);

        // R6: alerta aberto ainda precisa da família; só sai depois de encerrado.
        if (!alerta.estaEncerrado()) {
            throw new RegraDeNegocioException("R6: o alerta " + id + " ainda está aberto. Encerre antes de excluir");
        }

        repository.delete(alerta);
    }

    // 404 se o alerta não existir.
    private Alerta buscarAlerta(Long id) {
        return repository.findById(id).orElseThrow(() -> new AlertaNaoEncontradoException(id));
    }
}
