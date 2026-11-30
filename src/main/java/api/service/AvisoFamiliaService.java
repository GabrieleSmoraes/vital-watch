package api.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import api.dto.AlertaEventoDTO;
import api.dto.ClimaIdosoDTO;
import api.model.Alerta;
import api.repository.AlertaRepository;

// Trabalho do consumer da fila: monta o aviso para a família com o risco de
// agora (R5, que consulta o Open-Meteo) e grava no alerta quando avisou.
@Service
public class AvisoFamiliaService {

    private static final Logger log = LoggerFactory.getLogger(AvisoFamiliaService.class);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");
    private static final int TAMANHO_MAXIMO = 1000;

    private final AlertaRepository alertaRepository;
    private final ClimaService climaService;

    public AvisoFamiliaService(AlertaRepository alertaRepository, ClimaService climaService) {
        this.alertaRepository = alertaRepository;
        this.climaService = climaService;
    }

    @Transactional
    public void avisar(AlertaEventoDTO evento) {
        Optional<Alerta> encontrado = alertaRepository.findById(evento.alertaId());
        if (encontrado.isEmpty()) {
            log.warn("Alerta {} não existe mais; aviso à família ignorado", evento.alertaId());
            return;
        }

        ClimaIdosoDTO situacao = climaService.avaliar(evento.idosoId(), ClimaService.LATITUDE_PADRAO,
                ClimaService.LONGITUDE_PADRAO);

        String texto = "Vital Watch: " + evento.nomeIdoso() + " teve " + evento.batimentos() + " batimentos em "
                + evento.dataHoraMedicao().format(DATA_HORA) + ", "
                + ("ALTO".equals(evento.tipo()) ? "acima" : "abaixo") + " do limite de " + evento.limite()
                + ". Risco agora: " + situacao.risco() + ". " + String.join("; ", situacao.recomendacoes()) + ".";
        if (texto.length() > TAMANHO_MAXIMO) {
            texto = texto.substring(0, TAMANHO_MAXIMO);
        }

        encontrado.get().registrarAviso(texto, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        log.info("[AVISO À FAMÍLIA] alerta {}: {}", evento.alertaId(), texto);
    }
}
