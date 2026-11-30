package api.mapper;

import org.springframework.stereotype.Component;

import api.client.OpenMeteoAgoraDTO;
import api.dto.ClimaDTO;

@Component
public class ClimaMapper {

    public ClimaDTO toClima(OpenMeteoAgoraDTO.Atual atual) {
        return new ClimaDTO(atual.temperature_2m(), atual.apparent_temperature(), atual.relative_humidity_2m(),
                descricao(atual.weather_code()), atual.time());
    }

    // Códigos WMO usados pelo Open-Meteo.
    private String descricao(Integer codigo) {
        if (codigo == null) {
            return "Sem informação";
        }
        return switch (codigo) {
            case 0 -> "Céu limpo";
            case 1, 2 -> "Parcialmente nublado";
            case 3 -> "Nublado";
            case 45, 48 -> "Neblina";
            case 51, 53, 55, 56, 57 -> "Garoa";
            case 61, 63, 65, 66, 67, 80, 81, 82 -> "Chuva";
            case 71, 73, 75, 77, 85, 86 -> "Neve";
            case 95, 96, 99 -> "Trovoada";
            default -> "Código do tempo " + codigo;
        };
    }
}
