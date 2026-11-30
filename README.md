# Vital Watch

O Vital Watch é uma API que recebe os batimentos enviados pelo relógio de idosos com problemas cardíacos que moram sozinhos e registra um alerta para a família quando uma medição sai do normal. No Projeto Final, ela passou a consultar o clima de onde o idoso está (Open-Meteo) para avisar a família quando calor ou frio forte aumentam o risco, e a montar o aviso de cada alerta em segundo plano, por uma fila do RabbitMQ.

Projeto Final da disciplina de Backend (Engenharia de Software, SATC). **N3: continuação da Etapa 1 com a carta-desafio C1 (Elo Externo) e a carta bônus C★ (Mensageiro Interestelar).**

## Índice

- [Integrantes](#integrantes)
- [O problema](#o-problema)
- [Tecnologias](#tecnologias)
- [Limitações](#limitações)
- [Arquitetura](#arquitetura)
- [Entidades](#entidades)
- [Rotas](#rotas)
- [Erros](#erros)
- [Como executar](#como-executar)
- [Carta-desafio: C1 Elo Externo](#carta-desafio-c1-elo-externo)
- [Carta bônus: C★ Mensageiro Interestelar](#carta-bônus-c-mensageiro-interestelar)
- [Documentação](#documentação)

## Integrantes

| Nome | GitHub |
|---|---|
| Gabriele Moraes | [@GabrieleSmoraes](https://github.com/GabrieleSmoraes) |
| Leticia Juvencio | [@LeticiaJuvencio](https://github.com/LeticiaJuvencio) |
| Camila da Rosa | [@camiladarosa789-ux](https://github.com/camiladarosa789-ux) |

## O problema

**Tema sorteado:** Saúde e Bem-Estar

Muitos idosos com problemas cardíacos, ou com outras condições que alteram os batimentos, moram sozinhos. Se um deles passa mal em casa, pode não conseguir pedir ajuda, e a família, que cuida à distância, só fica sabendo depois. Com o Vital Watch, o relógio envia os batimentos para a API, que registra um alerta quando a medição sai dos limites daquele idoso. A família consulta os alertas e registra o que foi feito. O sistema ajuda a acompanhar, mas não dá diagnóstico.

**Aplicação prática: Integração com Sistemas Físicos (IoT).** O relógio do idoso é o sensor: cada leitura de batimento chega pela rota `POST /medicoes`, e a API decide na hora se ela vira alerta. As leituras são simuladas pelo Swagger ou pelo Postman.

**Quem usa o sistema:**

| Quem | O que faz no sistema |
|---|---|
| Familiar ou cuidador | Cadastra o idoso e os limites dele, consulta o histórico de medições e os alertas, encerra cada alerta informando o que foi feito e consulta o risco do dia com o clima |
| Relógio do idoso (simulado) | Envia as medições de batimento |

**Regras de negócio.**

| # | Regra | Onde está no código | Rota que usa |
|---|---|---|---|
| R1 | Cada idoso tem um limite mínimo e um máximo de batimentos (padrão: 60 a 100 por minuto). Uma medição fora desses limites gera um alerta. O cadastro é recusado se o mínimo não for menor que o máximo. | `IdosoService` (limites) e `MedicaoService` (gera o alerta) | `POST`/`PUT /idosos`, `POST`/`PUT /medicoes` |
| R2 | Se a medição vier marcada como exercício, batimento alto só gera alerta acima de 220 menos a idade do idoso. O limite mínimo continua igual. | `MedicaoService`, que calcula a idade no dia da medição | `POST`/`PUT /medicoes` |
| R3 | Uma medição repetida (mesmo idoso, mesma data e hora) é recusada com erro 400. | `MedicaoService`, com as consultas do `MedicaoRepository` | `POST`/`PUT /medicoes` |
| R4 | Um alerta já encerrado não pode ser encerrado de novo (erro 400). Para encerrar, é preciso informar o que foi feito. | `AlertaService.encerrar` e `AlertaRequestDTO` | `PUT /alertas/{id}/encerrar` |
| R5 | Risco do dia: calor forte (sensação térmica de 32 °C ou mais) ou frio forte (12 °C ou menos) conta como um fator de risco; ter alerta em aberto conta como outro. Nenhum fator = `BAIXO`, um = `MEDIO`, os dois = `ALTO`. | `ClimaService.avaliar` | `GET /idosos/{id}/clima` |
| R6 | O histórico de saúde não se perde: idoso com medições não pode ser excluído, medição que gerou alerta não pode ser alterada nem excluída, e alerta só pode ser excluído depois de encerrado. | `IdosoService.excluir`, `MedicaoService.atualizar`/`excluir` e `AlertaService.excluir` | `DELETE /idosos/{id}`, `PUT`/`DELETE /medicoes/{id}`, `DELETE /alertas/{id}` |

Quando R1, R3, R4 ou R6 barram um pedido, a API devolve `400` com a regra explicada na mensagem. A R2 não barra nada: ela muda o limite usado para decidir se a medição gera alerta. A R5 também não barra: ela calcula o risco.

Os valores são de referência, e o projeto usa dados fictícios. Fontes: [MedlinePlus](https://medlineplus.gov/ency/article/003399.htm) (60 a 100 em repouso), [Manual MSD](https://www.msdmanuals.com/home/multimedia/table/estimating-target-heart-rate) (220 menos a idade). Os limites de 32 °C e 12 °C da R5 são escolha do grupo.

## Tecnologias

| O quê | Qual |
|---|---|
| Linguagem | Java 25 |
| Framework | Spring Boot 3.5 (Web, Validation, Data JPA) |
| Banco de dados | PostgreSQL 16, em Docker (`docker-compose.yml`) |
| Migrations | Flyway |
| Documentação da API | springdoc-openapi (Swagger UI) |
| Cliente HTTP (carta C1) | `RestClient` do Spring, que já vem no `spring-boot-starter-web` |
| API externa (carta C1) | [Open-Meteo](https://open-meteo.com/): gratuita, sem cadastro e sem chave |
| Mensageria (carta bônus) | RabbitMQ 3.13, em Docker (`docker-compose.yml`), com `spring-boot-starter-amqp` |

## Limitações

- O relógio é simulado: as medições são enviadas pelo Swagger ou pelo Postman.
- A família consulta os alertas e o risco na API; não há envio de SMS nem notificação no celular. O aviso montado pela fila fica gravado no alerta (`avisoFamilia`).
- Se o RabbitMQ estiver fora do ar no momento em que o alerta nasce, o aviso daquele alerta não é montado. O alerta fica gravado normalmente e aparece em `GET /alertas`.
- O lugar do idoso para o clima vem por latitude e longitude na URL (padrão: Criciúma). O cadastro do idoso não guarda endereço.
- O risco da R5 é uma orientação para a família, não um diagnóstico médico.
- Não há login (não faz parte da carta sorteada).
- Não há testes automatizados nem front-end.

## Arquitetura

A API é organizada em camadas. Uma requisição entra pelo Controller, passa pelo Service, que aplica as regras de negócio, e chega ao banco pelo Repository; a resposta faz o caminho de volta. O Mapper converte DTO em entidade e entidade em DTO.

Na carta C1 entra um caminho novo: o `ClimaService` usa o `OpenMeteoClient` (pacote `client`) para buscar o clima em outro sistema, e junta com o que vem dos Repositories.

```
ClimaController ──> ClimaService ──> OpenMeteoClient ──HTTP──> api.open-meteo.com
                         │
                         └──> IdosoRepository, MedicaoRepository, AlertaRepository (nosso banco)
```

| Entidade | Migration | Model | Repository | DTOs | Mapper | Service | Controller |
|---|---|---|---|---|---|---|---|
| Idoso | `V1__criar_idosos.sql` | `Idoso` | `IdosoRepository` | `IdosoRequestDTO`, `IdosoResponseDTO` | `IdosoMapper` | `IdosoService` (R1, R6) | `IdosoController` |
| Medicao | `V2__criar_medicoes.sql` | `Medicao` | `MedicaoRepository` | `MedicaoRequestDTO`, `MedicaoResponseDTO` | `MedicaoMapper` | `MedicaoService` (R1, R2, R3, R6) | `MedicaoController` |
| Alerta | `V3__criar_alertas.sql` | `Alerta` | `AlertaRepository` | `AlertaRequestDTO`, `AlertaResponseDTO` | `AlertaMapper` | `AlertaService` (R4, R6) | `AlertaController` |
| Clima (carta C1, sem tabela) | Nenhuma | Nenhum | Nenhum: usa o `OpenMeteoClient` | `ClimaDTO`, `ClimaIdosoDTO` | `ClimaMapper` | `ClimaService` (R5) | `ClimaController` |

Também fazem parte do projeto: `ApiExceptionHandler`, `ErroDTO`, `CampoErroDTO`, `RecursoNaoEncontradoException`, `RegraDeNegocioException`, `OpenApiConfig` e uma exceção de "não encontrado" por entidade (`IdosoNaoEncontradoException`, `MedicaoNaoEncontradaException` e `AlertaNaoEncontradoException`).

Na carta bônus entra o pacote `messaging`: o `AlertaEventoPublisher` (producer) e o `AlertaEventoListener` (consumer), com a fila declarada no `RabbitConfig`.

Quem cria os alertas é o `MedicaoService`, chamando `AlertaService.criar` no momento em que a medição chega: o cliente nunca cria um alerta direto. Por isso não existe `POST /alertas`, e o `AlertaRequestDTO` serve para encerrar, trazendo só o que a família fez.

## Entidades

| Entidade | O que representa | Como se relaciona |
|---|---|---|
| Idoso | Uma pessoa acompanhada pelo sistema, com os seus limites de batimento | Tem várias medições (`@OneToMany`) |
| Medicao | Um batimento enviado pelo relógio, com a data e a hora e se a pessoa estava em exercício | Pertence a um idoso (`@ManyToOne`); pode gerar um alerta |
| Alerta | O aviso de que uma medição saiu dos limites, que a família encerra dizendo o que fez | Vem de exatamente uma medição (`@OneToOne`) |

Atributos, tipos e o diagrama das tabelas estão em [docs/modelo-de-dominio.md](docs/modelo-de-dominio.md).

## Rotas

| Verbo | Caminho | O que faz | Regra | Sucesso | Erros |
|---|---|---|---|---|---|
| `POST` | `/idosos` | Cadastra um idoso com os limites de batimento | R1 | `201` | `400` |
| `GET` | `/idosos` | Lista os idosos, paginado, com filtro `nome` | Nenhuma | `200` | `400` |
| `GET` | `/idosos/{id}` | Busca um idoso | Nenhuma | `200` | `404` |
| `PUT` | `/idosos/{id}` | Altera um idoso | R1 | `200` | `400`, `404` |
| `DELETE` | `/idosos/{id}` | Exclui um idoso sem medições | R6 | `204` | `400`, `404` |
| `GET` | `/idosos/{id}/clima` | **Carta C1.** Clima de agora + dados do idoso + risco | R5 | `200` | `400`, `404` |
| `POST` | `/medicoes` | Registra uma medição e gera o alerta se ela sair dos limites | R1, R2 e R3 | `201` | `400`, `404` |
| `GET` | `/medicoes` | Histórico paginado, com filtros `idosoId`, `de` e `ate` | Nenhuma | `200` | `400` |
| `GET` | `/medicoes/{id}` | Busca uma medição | Nenhuma | `200` | `404` |
| `PUT` | `/medicoes/{id}` | Corrige uma medição que não gerou alerta | R1, R2, R3 e R6 | `200` | `400`, `404` |
| `DELETE` | `/medicoes/{id}` | Exclui uma medição que não gerou alerta | R6 | `204` | `400`, `404` |
| `GET` | `/alertas` | Lista os alertas, paginado, com filtros `idosoId`, `tipo` e `encerrado` | Nenhuma | `200` | `400` |
| `GET` | `/alertas/{id}` | Busca um alerta | Nenhuma | `200` | `404` |
| `PUT` | `/alertas/{id}/encerrar` | Encerra o alerta com o que foi feito | R4 | `200` | `400`, `404` |
| `DELETE` | `/alertas/{id}` | Exclui um alerta encerrado | R6 | `204` | `400`, `404` |

**Paginação e ordenação.** Todo `GET` de listagem aceita `page` (começa em 0), `size` (padrão 10) e `sort` (ex.: `sort=batimentos,desc`). A resposta vem assim:

```json
{
  "content": [ { "id": 1, "nome": "Maria Silva", "dataNascimento": "1950-03-15", "limiteMinimo": 60, "limiteMaximo": 100 } ],
  "page": { "size": 10, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

Exemplos de filtro: `GET /idosos?nome=maria`, `GET /medicoes?idosoId=1&de=2026-11-01T00:00:00&ate=2026-11-30T23:59:59`, `GET /alertas?encerrado=false&tipo=ALTO`.

### Exemplo: registrar uma medição

A Maria (60 a 100) mandou 130 batimentos em repouso.

```http
POST /medicoes
Content-Type: application/json

{
  "idosoId": 1,
  "batimentos": 130,
  "dataHoraMedicao": "2026-11-30T07:10:00",
  "emExercicio": false
}
```

Resposta, `201 Created`. Entra o id do idoso e ele volta completo; `gerouAlerta` diz que a medição passou do limite (R1):

```json
{
  "id": 1,
  "idoso": { "id": 1, "nome": "Maria Silva", "dataNascimento": "1950-03-15", "limiteMinimo": 60, "limiteMaximo": 100 },
  "batimentos": 130,
  "dataHoraMedicao": "2026-11-30T07:10:00",
  "emExercicio": false,
  "gerouAlerta": true
}
```

### Exemplo: clima e risco (carta C1)

A Maria tem um alerta aberto e está em Teresina, num dia quente:

```http
GET /idosos/1/clima?latitude=-5.09&longitude=-42.80
```

Resposta, `200 OK`. O `clima` veio do Open-Meteo; o resto veio do nosso banco. Calor forte + alerta aberto = risco `ALTO` (R5):

```json
{
  "idoso": { "id": 1, "nome": "Maria Silva", "dataNascimento": "1950-03-15", "limiteMinimo": 60, "limiteMaximo": 100 },
  "ultimaMedicao": { "id": 2, "idoso": { "id": 1, "nome": "Maria Silva", "dataNascimento": "1950-03-15", "limiteMinimo": 60, "limiteMaximo": 100 }, "batimentos": 80, "dataHoraMedicao": "2026-11-30T08:00:00", "emExercicio": false, "gerouAlerta": false },
  "alertasAbertos": 1,
  "clima": { "temperatura": 38.8, "sensacaoTermica": 40.3, "umidade": 24, "descricao": "Céu limpo", "dataHora": "2026-11-30T14:15:00" },
  "risco": "ALTO",
  "recomendacoes": [
    "Calor forte (sensação de 40.3 °C): lembrar de beber água e evitar exercício nas horas mais quentes",
    "Há 1 alerta(s) em aberto: entrar em contato com o idoso"
  ],
  "aviso": null
}
```

O contrato completo, com todos os DTOs, está em [docs/contrato-da-api.md](docs/contrato-da-api.md).

## Erros

Todo erro sai no mesmo formato (`ErroDTO`). Este é o `400` da regra R4, quando a família tenta encerrar um alerta que já foi encerrado:

```json
{
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "R4: o alerta 1 já foi encerrado",
  "caminho": "/alertas/1/encerrar",
  "timestamp": "2026-11-30T09:16:14",
  "campos": []
}
```

| Status | Quando acontece | Exemplo de `mensagem` |
|---|---|---|
| `400` | Campo inválido no corpo (a lista `campos` diz qual corrigir) | `Dados inválidos: confira a lista de campos` |
| `400` | JSON ilegível ou data no formato errado | `Corpo da requisição inválido: confira o JSON e o formato das datas (...)` |
| `400` | Regra de negócio violada | `R6: a medição 1 gerou alerta e não pode ser excluída` |
| `400` | Parâmetro da URL com tipo errado ou ordenação por campo que não existe | `Parâmetro inválido: encerrado = talvez`, `Não dá para ordenar por altura` |
| `400` | Latitude ou longitude fora do planeta na rota de clima | `Latitude precisa estar entre -90 e 90` |
| `404` | Id de idoso, medição ou alerta que não existe | `Idoso não encontrado: 99` |

Se o Open-Meteo falhar, a rota de clima **não** devolve erro: veja [a carta C1](#carta-desafio-c1-elo-externo).

## Como executar

Pré-requisitos: JDK 25, Docker Desktop aberto e Git. O endereço e a senha do banco (só de desenvolvimento) já estão no `application.properties` e no `docker-compose.yml`: não precisa configurar nada.

```bash
git clone https://github.com/GabrieleSmoraes/vital-watch.git
cd vital-watch

docker compose up -d          # sobe o PostgreSQL (porta 5437) e o RabbitMQ (porta 5673)
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Com a API no ar:

| Endereço | O que é |
|---|---|
| <http://localhost:8080/swagger-ui.html> | Swagger UI: as rotas, com **Try it out** para enviar requisições |
| <http://localhost:8080/v3/api-docs> | O contrato OpenAPI em JSON |
| <http://localhost:15673> | Painel do RabbitMQ (usuário e senha: `vitalwatch`): a fila `vitalwatch.avisos-familia` |

No Postman, importe todas as rotas de uma vez: **Import** → **Link** → `http://localhost:8080/v3/api-docs`.

Roteiro para ver as regras funcionando:

1. Cadastre a Maria com `POST /idosos`: `{"nome": "Maria Silva", "dataNascimento": "1950-03-15"}`. Sem limites, ela fica com 60 e 100 (R1).
2. Mande `POST /medicoes` com 130 batimentos e `emExercicio: false`: volta `gerouAlerta: true` (R1).
3. Mande 130 com `emExercicio: true` em outro horário: volta `gerouAlerta: false`, porque em exercício o limite da Maria, com 76 anos, é 220 − 76 = 144 (R2).
4. Repita a medição do passo 2, com a mesma data e hora: `400` da R3.
5. Chame `GET /idosos/1/clima`: vem o clima de Criciúma, o alerta aberto e o risco (R5). Troque para `?latitude=-5.09&longitude=-42.80` (Teresina) para ver o calor pesar.
6. Tente `DELETE /medicoes/1` ou `DELETE /alertas/1`: `400` da R6.
7. Encerre o alerta com `PUT /alertas/1/encerrar`, mandando `{"providencia": "Liguei para ela, estava bem"}`. Encerre de novo: `400` da R4. Agora o `DELETE /alertas/1` funciona.
8. Veja o histórico em `GET /medicoes?idosoId=1` e os alertas abertos em `GET /alertas?encerrado=false`.

Para parar: `Ctrl+C` na API e `docker compose stop` no banco. Para apagar o banco e rodar as migrations do zero: `docker compose down -v` e suba de novo.

## Carta-desafio: C1 Elo Externo

**Carta sorteada:** C1 Elo Externo (Aula 12, Integração de Serviços): consumir uma API pública real.

**O que foi feito.** A rota `GET /idosos/{id}/clima` consulta o tempo de agora no [Open-Meteo](https://open-meteo.com/) e junta com os dados do idoso que estão no nosso banco: a última medição e quantos alertas estão abertos. Com as duas coisas, a regra R5 calcula o risco do dia e monta as recomendações para a família. Faz sentido no tema: calor e frio fortes pesam no coração de quem já tem problema cardíaco, e o risco fica maior quando o relógio já avisou que algo não está bem.

| Critério da carta | Como foi atendido |
|---|---|
| Consome uma API externa real com `RestClient` | `OpenMeteoClient` (pacote `client`) chama `GET https://api.open-meteo.com/v1/forecast` com `current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code`. O endereço fica em `clima.url` no `application.properties` |
| Falha do serviço externo não derruba a aplicação | Timeouts de 2 s para conectar e 3 s para responder (`spring.http.client.*`). Qualquer falha vira `ClimaIndisponivelException`; o `ClimaService` captura, registra um log `WARN` e responde `200` sem o clima, com o campo `aviso` explicando e o risco calculado só com os alertas (fallback) |
| Junta o dado externo com dados do sistema | A resposta `ClimaIdosoDTO` traz o idoso, a última medição e os alertas abertos (nosso banco) junto do clima (Open-Meteo), e o risco só existe com os dois |

**Como ver o fallback.** Suba a API apontando o clima para um endereço que não responde:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--clima.url=http://10.255.255.1
```

`GET /idosos/1/clima` responde `200` em uns 2 segundos, com `"clima": null` e:

```json
"aviso": "Não foi possível consultar o clima agora (sem resposta de http://10.255.255.1 (HttpConnectTimeoutException)). O risco foi calculado só com os alertas do idoso."
```

## Carta bônus: C★ Mensageiro Interestelar

**Broker:** RabbitMQ 3.13, serviço `rabbitmq` do `docker-compose.yml`.

**Evento publicado:** `alerta.gerado`. Toda vez que uma medição sai dos limites e vira alerta (R1 e R2), o `AlertaService.criar` grava o alerta e o `AlertaEventoPublisher` publica a mensagem na exchange `vitalwatch.eventos`, que entrega na fila `vitalwatch.avisos-familia`. A mensagem (`AlertaEventoDTO`, em JSON) leva o id do alerta, o idoso, o tipo, os batimentos, o limite e a hora da medição. A publicação acontece depois do commit, para o consumer nunca procurar um alerta que ainda não está no banco.

**O que o consumer faz:** o `AlertaEventoListener` lê a fila numa thread do RabbitMQ, separada da requisição, e chama o `AvisoFamiliaService`. Ele calcula o risco de agora (R5, que consulta o Open-Meteo da carta C1), monta o texto do aviso para a família e grava no alerta os campos `avisoFamilia` e `familiaAvisadaEm`. Por isso a consulta ao clima, que é lenta e depende de outro sistema, sai do caminho do `POST /medicoes`: o relógio recebe a resposta na hora.

| Critério da carta | Como foi atendido |
|---|---|
| Producer publicando num broker real, rodando via Docker | `AlertaEventoPublisher` com `RabbitTemplate`; RabbitMQ no `docker-compose.yml`. A exchange, a fila e a ligação são criadas pela própria API (`RabbitConfig`) |
| Consumer separado, processando de forma assíncrona | `AlertaEventoListener` com `@RabbitListener`, que roda em outra thread e chama o `AvisoFamiliaService` |
| Broker lento ou fora do ar não trava a rota | A publicação tem `try/catch`: com o RabbitMQ parado, o `POST /medicoes` responde `201` (medimos 0,06 s) e fica um log `WARN`. Com o RabbitMQ travado (`docker pause`), também respondeu `201` na hora, e a mensagem foi processada quando ele voltou. `spring.rabbitmq.connection-timeout=2s` limita a espera, e a API sobe mesmo sem o RabbitMQ e se reconecta sozinha quando ele volta |

**Como ver funcionando:**

1. Com tudo no ar, mande uma medição que gera alerta (`POST /medicoes` com 130 batimentos em repouso). A resposta chega na hora com `gerouAlerta: true`.
2. No mesmo instante, `GET /alertas/1` pode vir com `avisoFamilia` vazio: o consumer ainda não processou.
3. Um segundo depois, `GET /alertas/1` traz o aviso:

```json
"avisoFamilia": "Vital Watch: Maria Silva teve 130 batimentos em 30/11 às 07:10, acima do limite de 100. Risco agora: MEDIO. Há 1 alerta(s) em aberto: entrar em contato com o idoso.",
"familiaAvisadaEm": "2026-11-30T14:35:32"
```

No console aparecem as duas pontas, cada uma na sua thread:

```
[nio-8080-exec-1] api.messaging.AlertaEventoPublisher : Evento publicado: alerta.gerado (alerta 1)
[ntContainer#0-1] api.service.AvisoFamiliaService     : [AVISO À FAMÍLIA] alerta 1: Vital Watch: Maria Silva teve 130 batimentos ...
```

4. Para ver o broker caindo: `docker compose stop rabbitmq` e mande outra medição fora do limite. Volta `201` do mesmo jeito, e o console mostra `WARN ... Não foi possível publicar alerta.gerado (alerta 2): RabbitMQ indisponível (AmqpConnectException)`. Depois, `docker compose start rabbitmq`: a API se reconecta sozinha.

## Documentação

| Documento | O que tem |
|---|---|
| [Modelo de domínio](docs/modelo-de-dominio.md) | Entidades, relacionamentos, diagrama das tabelas, migrations |
| [Contrato da API](docs/contrato-da-api.md) | Todas as rotas, os DTOs, exemplos de JSON e erros |
| [Autoavaliação](docs/autoavaliacao.md) | Os critérios da revisão do código da Etapa 1, marcados pelo grupo |
