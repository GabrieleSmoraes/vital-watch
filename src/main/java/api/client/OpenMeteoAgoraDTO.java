package api.client;

import java.time.LocalDateTime;

// Resposta do Open-Meteo com os nomes do JSON dele. Só o que a API usa.
public record OpenMeteoAgoraDTO(
        Double latitude,
        Double longitude,
        Atual current
) {

    public record Atual(
            LocalDateTime time,
            Double temperature_2m,
            Double apparent_temperature,
            Integer relative_humidity_2m,
            Integer weather_code
    ) {
    }
}
