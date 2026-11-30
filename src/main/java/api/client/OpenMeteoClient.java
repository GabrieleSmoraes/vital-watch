package api.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class OpenMeteoClient {

    private static final String MEDIDAS = "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code";

    private final String url;
    private final RestClient restClient;

    public OpenMeteoClient(RestClient.Builder builder, @Value("${clima.url}") String url) {
        this.url = url;
        this.restClient = builder.baseUrl(url).build();
    }

    // GET /v1/forecast?latitude=...&longitude=...&current=...
    public OpenMeteoAgoraDTO buscarAgora(double latitude, double longitude) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/forecast")
                            .queryParam("latitude", latitude)
                            .queryParam("longitude", longitude)
                            .queryParam("current", MEDIDAS)
                            .queryParam("timezone", "auto")
                            .build())
                    .retrieve()
                    .body(OpenMeteoAgoraDTO.class);
        } catch (RestClientResponseException e) {
            throw new ClimaIndisponivelException("o Open-Meteo respondeu " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            String motivo = e.getCause() != null ? e.getCause().getClass().getSimpleName() : e.getClass().getSimpleName();
            throw new ClimaIndisponivelException("sem resposta de " + url + " (" + motivo + ")", e);
        }
    }
}
