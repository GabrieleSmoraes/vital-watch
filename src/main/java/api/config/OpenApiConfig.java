// Declara o pacote das classes de configuração da aplicação.
package api.config;

// Importa a anotação que permite declarar beans por método.
import org.springframework.context.annotation.Bean;
// Importa a anotação que marca a classe como fonte de configuração.
import org.springframework.context.annotation.Configuration;

// Importa o modelo Java do documento OpenAPI.
import io.swagger.v3.oas.models.OpenAPI;
// Importa o bloco "info" (título, versão, descrição) do documento.
import io.swagger.v3.oas.models.info.Info;

// Aula 09 -- O springdoc monta o documento OpenAPI sozinho, lendo os
// Controllers (rotas, verbos, status) e os DTOs (formato do JSON). Este bean
// só completa o cabeçalho do documento: o que aparece no topo do Swagger UI
// em http://localhost:8080/swagger-ui.html.
// Diz ao Spring que esta classe declara beans.
@Configuration
public class OpenApiConfig {

    // O objeto devolvido aqui vira a raiz do JSON em /v3/api-docs.
    @Bean
    public OpenAPI apiDoProjeto() {
        // Monta o documento com o bloco "info" preenchido.
        return new OpenAPI()
                .info(new Info()
                        // Nome da API, em destaque no Swagger UI.
                        .title("Projeto Final - Vital Watch")
                        // Versão do contrato -- aqui, a etapa em que ele foi publicado.
                        .version("Projeto Final (N3) - carta C1 + bônus C★")
                        // Tema, integrantes e o que a API faz (aceita Markdown).
                        .description("API REST do Projeto Final da disciplina de Backend (SATC), "
                                + "tema **Saúde e Bem-Estar**. Recebe os batimentos enviados pelo relógio "
                                + "de idosos que moram sozinhos e registra um alerta para a família quando "
                                + "uma medição sai do normal. Carta C1 (Elo Externo): a rota "
                                + "`GET /idosos/{id}/clima` junta o clima do Open-Meteo com os dados do idoso. "
                                + "Grupo: Gabriele Moraes, Leticia Juvencio e "
                                + "Camila da Rosa. "
                                + "Todo corpo de requisição e de resposta é um **DTO** "
                                + "e todo erro 400/404 sai no formato `ErroDTO`."));
    }
}
