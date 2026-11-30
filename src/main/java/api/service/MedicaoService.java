package api.service;

import java.time.LocalDateTime;
import java.time.Period;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import api.dto.MedicaoRequestDTO;
import api.dto.MedicaoResponseDTO;
import api.mapper.MedicaoMapper;
import api.model.Idoso;
import api.model.Medicao;
import api.repository.IdosoRepository;
import api.repository.MedicaoRepository;

// CAMADA: Service
// RESPONSABILIDADE: registrar as medições enviadas pelo relógio, gerar o alerta
//                   quando o batimento sai dos limites do idoso, e listar,
//                   buscar, corrigir e excluir medições.
// REGRAS: R1 (medição fora dos limites gera alerta),
//         R2 (em exercício, o limite alto passa a ser 220 menos a idade),
//         R3 (medição repetida é recusada) e
//         R6 (medição que gerou alerta não pode ser alterada nem excluída).
// ROTAS ATENDIDAS: POST, GET, PUT e DELETE de /medicoes.
// SITUAÇÃO: implementada.
@Service
public class MedicaoService {

    // R2: a conta da frequência máxima em exercício é 220 menos a idade.
    private static final int FREQUENCIA_MAXIMA_BASE = 220;

    private final MedicaoRepository repository;
    private final IdosoRepository idosoRepository;
    private final AlertaService alertaService;
    private final MedicaoMapper mapper;

    public MedicaoService(MedicaoRepository repository, IdosoRepository idosoRepository,
                          AlertaService alertaService, MedicaoMapper mapper) {
        this.repository = repository;
        this.idosoRepository = idosoRepository;
        this.alertaService = alertaService;
        this.mapper = mapper;
    }

    // @Transactional: gravar a medição e o alerta acontecem juntos. Se uma parte
    // falhar, nenhuma fica gravada.
    @Transactional
    public MedicaoResponseDTO criar(MedicaoRequestDTO dto) {
        Idoso idoso = buscarIdoso(dto.idosoId());

        // R3: a mesma medição não pode ser registrada duas vezes.
        if (repository.existsByIdosoIdAndDataHoraMedicao(idoso.getId(), dto.dataHoraMedicao())) {
            throw new RegraDeNegocioException("R3: já existe uma medição deste idoso com a mesma data e hora");
        }

        Medicao salva = repository.save(mapper.toEntity(dto, idoso));
        boolean gerouAlerta = gerarAlertaSeForaDosLimites(salva);
        return mapper.toResponse(salva, gerouAlerta);
    }

    @Transactional(readOnly = true)
    public Page<MedicaoResponseDTO> listar(Long idosoId, LocalDateTime de, LocalDateTime ate, Pageable pageable) {
        if (de != null && ate != null && de.isAfter(ate)) {
            throw new RegraDeNegocioException("A data inicial (de) precisa ser antes da final (ate)");
        }
        return repository.buscar(idosoId, de, ate, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public MedicaoResponseDTO buscarPorId(Long id) {
        return toResponse(buscarMedicao(id));
    }

    @Transactional
    public MedicaoResponseDTO atualizar(Long id, MedicaoRequestDTO dto) {
        Medicao medicao = buscarMedicao(id);
        Idoso idoso = buscarIdoso(dto.idosoId());

        // R6: o alerta foi calculado com estes valores, então eles não mudam mais.
        if (alertaService.existeParaMedicao(id)) {
            throw new RegraDeNegocioException("R6: a medição " + id + " gerou alerta e não pode ser alterada");
        }

        // R3: a correção não pode cair em cima de outra medição do mesmo idoso.
        if (repository.existsByIdosoIdAndDataHoraMedicaoAndIdNot(idoso.getId(), dto.dataHoraMedicao(), id)) {
            throw new RegraDeNegocioException("R3: já existe uma medição deste idoso com a mesma data e hora");
        }

        medicao.atualizar(idoso, dto.batimentos(), dto.dataHoraMedicao(), dto.emExercicio());
        boolean gerouAlerta = gerarAlertaSeForaDosLimites(medicao);
        return mapper.toResponse(medicao, gerouAlerta);
    }

    @Transactional
    public void excluir(Long id) {
        Medicao medicao = buscarMedicao(id);

        // R6: medição com alerta é a prova do alerta.
        if (alertaService.existeParaMedicao(id)) {
            throw new RegraDeNegocioException("R6: a medição " + id + " gerou alerta e não pode ser excluída");
        }

        repository.delete(medicao);
    }

    // R1 e R2: compara o batimento com os limites do idoso e grava um alerta se
    // ele sair dos limites. Devolve se gerou alerta.
    private boolean gerarAlertaSeForaDosLimites(Medicao medicao) {
        Idoso idoso = medicao.getIdoso();
        int batimentos = medicao.getBatimentos();

        // R1: abaixo do limite mínimo. O mínimo é o mesmo com ou sem exercício (R2).
        if (batimentos < idoso.getLimiteMinimo()) {
            alertaService.criar(medicao, "BAIXO", idoso.getLimiteMinimo());
            return true;
        }

        // R1: o limite alto é o máximo cadastrado no idoso...
        int limiteMaximo = idoso.getLimiteMaximo();
        // R2: ...mas, em exercício, passa a ser 220 menos a idade no dia da medição.
        if (medicao.getEmExercicio()) {
            int idade = Period.between(idoso.getDataNascimento(), medicao.getDataHoraMedicao().toLocalDate())
                    .getYears();
            limiteMaximo = FREQUENCIA_MAXIMA_BASE - idade;
        }

        // R1: acima do limite alto.
        if (batimentos > limiteMaximo) {
            alertaService.criar(medicao, "ALTO", limiteMaximo);
            return true;
        }

        // Dentro dos limites: a medição fica gravada, sem alerta.
        return false;
    }

    private MedicaoResponseDTO toResponse(Medicao medicao) {
        return mapper.toResponse(medicao, alertaService.existeParaMedicao(medicao.getId()));
    }

    private Medicao buscarMedicao(Long id) {
        return repository.findById(id).orElseThrow(() -> new MedicaoNaoEncontradaException(id));
    }

    private Idoso buscarIdoso(Long id) {
        return idosoRepository.findById(id).orElseThrow(() -> new IdosoNaoEncontradoException(id));
    }
}
