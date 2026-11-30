package api.dto;

import java.time.Instant;
import java.time.LocalDateTime;

// A mensagem "alerta gerado" que vai para a fila. Não sai em nenhuma rota.
public record AlertaEventoDTO(
        Long alertaId,
        Long idosoId,
        String nomeIdoso,
        String tipo,
        Integer batimentos,
        Integer limite,
        LocalDateTime dataHoraMedicao,
        Instant ocorridoEm
) {
}
