package api.service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import api.client.ClimaIndisponivelException;
import api.client.OpenMeteoAgoraDTO;
import api.client.OpenMeteoClient;
import api.dto.ClimaDTO;
import api.dto.ClimaIdosoDTO;
import api.dto.MedicaoResponseDTO;
import api.mapper.ClimaMapper;
import api.mapper.IdosoMapper;
import api.mapper.MedicaoMapper;
import api.model.Idoso;
import api.repository.AlertaRepository;
import api.repository.IdosoRepository;
import api.repository.MedicaoRepository;

// Junta os dados do idoso (nosso banco) com o clima de agora (Open-Meteo) e
// calcula o risco (R5). Se o Open-Meteo falhar, responde só com os nossos dados.
@Service
public class ClimaService {

    private static final Logger log = LoggerFactory.getLogger(ClimaService.class);

    // R5: sensação térmica a partir da qual o calor ou o frio viram risco para o idoso.
    private static final double CALOR = 32.0;
    private static final double FRIO = 12.0;

    // Criciúma: usado quando o lugar do idoso não é informado.
    public static final double LATITUDE_PADRAO = -28.6775;
    public static final double LONGITUDE_PADRAO = -49.3697;

    private final OpenMeteoClient client;
    private final IdosoRepository idosoRepository;
    private final MedicaoRepository medicaoRepository;
    private final AlertaRepository alertaRepository;
    private final ClimaMapper climaMapper;
    private final IdosoMapper idosoMapper;
    private final MedicaoMapper medicaoMapper;

    public ClimaService(OpenMeteoClient client, IdosoRepository idosoRepository, MedicaoRepository medicaoRepository,
                        AlertaRepository alertaRepository, ClimaMapper climaMapper, IdosoMapper idosoMapper,
                        MedicaoMapper medicaoMapper) {
        this.client = client;
        this.idosoRepository = idosoRepository;
        this.medicaoRepository = medicaoRepository;
        this.alertaRepository = alertaRepository;
        this.climaMapper = climaMapper;
        this.idosoMapper = idosoMapper;
        this.medicaoMapper = medicaoMapper;
    }

    @Transactional(readOnly = true)
    public ClimaIdosoDTO avaliar(Long idosoId, double latitude, double longitude) {
        validarCoordenadas(latitude, longitude);

        Idoso idoso = idosoRepository.findById(idosoId).orElseThrow(() -> new IdosoNaoEncontradoException(idosoId));

        MedicaoResponseDTO ultimaMedicao = medicaoRepository.findFirstByIdosoIdOrderByDataHoraMedicaoDesc(idosoId)
                .map(m -> medicaoMapper.toResponse(m, alertaRepository.existsByMedicaoId(m.getId())))
                .orElse(null);
        long alertasAbertos = alertaRepository.countByMedicaoIdosoIdAndDataHoraEncerramentoIsNull(idosoId);

        ClimaDTO clima = null;
        String aviso = null;
        try {
            clima = buscarClima(latitude, longitude);
        } catch (ClimaIndisponivelException e) {
            log.warn("Clima indisponível para o idoso {}: {}", idosoId, e.getMessage());
            aviso = "Não foi possível consultar o clima agora (" + e.getMessage()
                    + "). O risco foi calculado só com os alertas do idoso.";
        }

        List<String> recomendacoes = new ArrayList<>();
        int fatores = 0;

        // R5: calor ou frio forte contam como um fator de risco...
        if (clima != null) {
            double sensacao = clima.sensacaoTermica() != null ? clima.sensacaoTermica() : clima.temperatura();
            if (sensacao >= CALOR) {
                fatores++;
                recomendacoes.add("Calor forte (sensação de " + sensacao + " °C): lembrar de beber água e evitar exercício nas horas mais quentes");
            } else if (sensacao <= FRIO) {
                fatores++;
                recomendacoes.add("Frio forte (sensação de " + sensacao + " °C): manter o idoso agasalhado e a casa aquecida");
            }
        }

        // ...e alerta em aberto é o outro. Os dois juntos = risco ALTO.
        if (alertasAbertos > 0) {
            fatores++;
            recomendacoes.add("Há " + alertasAbertos + " alerta(s) em aberto: entrar em contato com o idoso");
        }

        if (recomendacoes.isEmpty()) {
            recomendacoes.add("Nada fora do normal agora");
        }

        String risco = fatores >= 2 ? "ALTO" : fatores == 1 ? "MEDIO" : "BAIXO";

        return new ClimaIdosoDTO(idosoMapper.toResponse(idoso), ultimaMedicao, alertasAbertos, clima, risco,
                recomendacoes, aviso);
    }

    private ClimaDTO buscarClima(double latitude, double longitude) {
        OpenMeteoAgoraDTO resposta = client.buscarAgora(latitude, longitude);
        if (resposta == null || resposta.current() == null || resposta.current().temperature_2m() == null) {
            throw new ClimaIndisponivelException("o Open-Meteo respondeu sem o tempo de agora", null);
        }
        return climaMapper.toClima(resposta.current());
    }

    private void validarCoordenadas(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90) {
            throw new RegraDeNegocioException("Latitude precisa estar entre -90 e 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new RegraDeNegocioException("Longitude precisa estar entre -180 e 180");
        }
    }
}
