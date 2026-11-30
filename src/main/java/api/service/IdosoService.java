package api.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import api.dto.IdosoRequestDTO;
import api.dto.IdosoResponseDTO;
import api.mapper.IdosoMapper;
import api.model.Idoso;
import api.repository.IdosoRepository;

// CAMADA: Service
// RESPONSABILIDADE: cadastrar, listar, buscar, alterar e excluir idosos.
// REGRAS: R1, na parte do cadastro: limites padrão e mínimo menor que o máximo.
//         R6, na parte do idoso: quem já tem medição não pode ser excluído.
// ROTAS ATENDIDAS: POST, GET, PUT e DELETE de /idosos.
// SITUAÇÃO: implementada.
@Service
public class IdosoService {

    private static final int LIMITE_MINIMO_PADRAO = 60;
    private static final int LIMITE_MAXIMO_PADRAO = 100;

    private final IdosoRepository repository;
    private final IdosoMapper mapper;

    public IdosoService(IdosoRepository repository, IdosoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public IdosoResponseDTO criar(IdosoRequestDTO dto) {
        Integer minimo = limiteMinimo(dto);
        Integer maximo = limiteMaximo(dto);
        validarLimites(minimo, maximo);

        Idoso salvo = repository.save(mapper.toEntity(dto, minimo, maximo));
        return mapper.toResponse(salvo);
    }

    public Page<IdosoResponseDTO> listar(String nome, Pageable pageable) {
        Page<Idoso> pagina = (nome == null || nome.isBlank())
                ? repository.findAll(pageable)
                : repository.findByNomeContainingIgnoreCase(nome.trim(), pageable);
        return pagina.map(mapper::toResponse);
    }

    public IdosoResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(buscarIdoso(id));
    }

    @Transactional
    public IdosoResponseDTO atualizar(Long id, IdosoRequestDTO dto) {
        Idoso idoso = buscarIdoso(id);
        Integer minimo = limiteMinimo(dto);
        Integer maximo = limiteMaximo(dto);
        validarLimites(minimo, maximo);

        idoso.atualizar(dto.nome(), dto.dataNascimento(), minimo, maximo);
        return mapper.toResponse(idoso);
    }

    @Transactional
    public void excluir(Long id) {
        Idoso idoso = buscarIdoso(id);

        // R6: o histórico de batimentos não se perde.
        if (!idoso.getMedicoes().isEmpty()) {
            throw new RegraDeNegocioException("R6: o idoso " + id + " já tem medições e não pode ser excluído");
        }

        repository.delete(idoso);
    }

    private Idoso buscarIdoso(Long id) {
        return repository.findById(id).orElseThrow(() -> new IdosoNaoEncontradoException(id));
    }

    // R1: quem não informa os limites fica com o padrão.
    private Integer limiteMinimo(IdosoRequestDTO dto) {
        return dto.limiteMinimo() != null ? dto.limiteMinimo() : LIMITE_MINIMO_PADRAO;
    }

    private Integer limiteMaximo(IdosoRequestDTO dto) {
        return dto.limiteMaximo() != null ? dto.limiteMaximo() : LIMITE_MAXIMO_PADRAO;
    }

    // R1: o limite mínimo precisa ser menor que o máximo.
    private void validarLimites(Integer minimo, Integer maximo) {
        if (minimo >= maximo) {
            throw new RegraDeNegocioException("R1: o limite mínimo precisa ser menor que o limite máximo");
        }
    }
}
