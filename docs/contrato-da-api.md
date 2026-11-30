# Contrato da API

## Convenções

| Item | Valor |
|---|---|
| Endereço base | `http://localhost:8080` |
| Formato | JSON, na requisição e na resposta |
| Datas | `yyyy-MM-dd`; data com hora: `yyyy-MM-ddTHH:mm:ss` |
| Erros | Sempre no formato `ErroDTO` (ver [Erros](#erros)) |
| Documentação viva | `http://localhost:8080/swagger-ui.html` |

## Rotas

Todas funcionam. As listagens são paginadas: `page` (começa em 0), `size` (padrão 10) e `sort` (`campo,asc` ou `campo,desc`). A resposta é `{"content": [...], "page": {"size", "number", "totalElements", "totalPages"}}`.

### Idosos

| Verbo | Caminho | O que faz | Entrada | Saída | Sucesso | Erros |
|---|---|---|---|---|---|---|
| `POST` | `/idosos` | Cadastra um idoso. Sem limites, usa 60 e 100 (R1) | `IdosoRequestDTO` | `IdosoResponseDTO` | `201` | `400` |
| `GET` | `/idosos` | Lista os idosos. Filtro opcional: `nome` (parte do nome). Ordem padrão: `nome` | Nenhuma | página de `IdosoResponseDTO` | `200` | `400` |
| `GET` | `/idosos/{id}` | Busca um idoso | Nenhuma | `IdosoResponseDTO` | `200` | `404` |
| `PUT` | `/idosos/{id}` | Altera um idoso. Sem limites, volta para 60 e 100 (R1) | `IdosoRequestDTO` | `IdosoResponseDTO` | `200` | `400`, `404` |
| `DELETE` | `/idosos/{id}` | Exclui um idoso que ainda não tem medição (R6) | Nenhuma | Nenhuma | `204` | `400`, `404` |

### Medições

| Verbo | Caminho | O que faz | Entrada | Saída | Sucesso | Erros |
|---|---|---|---|---|---|---|
| `POST` | `/medicoes` | Registra uma medição e gera o alerta se ela sair dos limites | `MedicaoRequestDTO` | `MedicaoResponseDTO` | `201` | `400`, `404` |
| `GET` | `/medicoes` | Histórico. Filtros opcionais: `idosoId`, `de` e `ate` (`yyyy-MM-ddTHH:mm:ss`). Ordem padrão: `dataHoraMedicao` decrescente | Nenhuma | página de `MedicaoResponseDTO` | `200` | `400` |
| `GET` | `/medicoes/{id}` | Busca uma medição | Nenhuma | `MedicaoResponseDTO` | `200` | `404` |
| `PUT` | `/medicoes/{id}` | Corrige uma medição que não gerou alerta (R6); R1, R2 e R3 valem de novo | `MedicaoRequestDTO` | `MedicaoResponseDTO` | `200` | `400`, `404` |
| `DELETE` | `/medicoes/{id}` | Exclui uma medição que não gerou alerta (R6) | Nenhuma | Nenhuma | `204` | `400`, `404` |

### Alertas

Não existe `POST /alertas`: quem cria o alerta é a API, quando a medição sai dos limites (`MedicaoService` chama `AlertaService.criar`).

| Verbo | Caminho | O que faz | Entrada | Saída | Sucesso | Erros |
|---|---|---|---|---|---|---|
| `GET` | `/alertas` | Lista os alertas. Filtros opcionais: `idosoId`, `tipo` (`ALTO`/`BAIXO`) e `encerrado` (`true`/`false`). Ordem padrão: `id` decrescente | Nenhuma | página de `AlertaResponseDTO` | `200` | `400` |
| `GET` | `/alertas/{id}` | Busca um alerta | Nenhuma | `AlertaResponseDTO` | `200` | `404` |
| `PUT` | `/alertas/{id}/encerrar` | Encerra o alerta com o que a família fez (R4) | `AlertaRequestDTO` | `AlertaResponseDTO` | `200` | `400`, `404` |
| `DELETE` | `/alertas/{id}` | Exclui um alerta encerrado (R6) | Nenhuma | Nenhuma | `204` | `400`, `404` |

### Clima (carta C1)

| Verbo | Caminho | O que faz | Entrada | Saída | Sucesso | Erros |
|---|---|---|---|---|---|---|
| `GET` | `/idosos/{id}/clima` | Junta o clima de agora (Open-Meteo) com a última medição e os alertas abertos do idoso, e calcula o risco (R5). Parâmetros opcionais `latitude` e `longitude` (padrão: Criciúma, -28.6775 e -49.3697). Se o Open-Meteo falhar, responde `200` com `clima` vazio e `aviso` | Nenhuma | `ClimaIdosoDTO` | `200` | `400`, `404` |

## DTOs

O que entra não é igual ao que sai: o cliente não envia `id` nem campos que a API decide.

| DTO | Direção | Campos | Validações |
|---|---|---|---|
| `IdosoRequestDTO` | entrada | `nome`, `dataNascimento`, `limiteMinimo`, `limiteMaximo` | `nome` obrigatório, até 100 caracteres; `dataNascimento` obrigatória e no passado; limites opcionais, maiores que zero |
| `IdosoResponseDTO` | saída | `id`, `nome`, `dataNascimento`, `limiteMinimo`, `limiteMaximo` | Nenhuma |
| `MedicaoRequestDTO` | entrada | `idosoId`, `batimentos`, `dataHoraMedicao`, `emExercicio` | todos obrigatórios; `batimentos` maior que zero; `dataHoraMedicao` não pode estar no futuro |
| `MedicaoResponseDTO` | saída | `id`, `idoso`, `batimentos`, `dataHoraMedicao`, `emExercicio`, `gerouAlerta` | Nenhuma. `gerouAlerta` é decidido pelas regras R1 e R2 |
| `AlertaRequestDTO` | entrada | `providencia` | obrigatória, até 255 caracteres (R4) |
| `AlertaResponseDTO` | saída | `id`, `medicao`, `tipo`, `limite`, `encerrado`, `providencia`, `dataHoraEncerramento`, `avisoFamilia`, `familiaAvisadaEm` | Nenhuma. `tipo` e `limite` são decididos pelas regras R1 e R2; `avisoFamilia` e `familiaAvisadaEm` são preenchidos pelo consumer da fila (carta bônus), um instante depois do alerta nascer |
| `ClimaDTO` | saída | `temperatura`, `sensacaoTermica`, `umidade`, `descricao`, `dataHora` | Nenhuma. Vem do Open-Meteo, traduzido pelo `ClimaMapper` |
| `ClimaIdosoDTO` | saída | `idoso`, `ultimaMedicao`, `alertasAbertos`, `clima`, `risco`, `recomendacoes`, `aviso` | Nenhuma. `risco` (`BAIXO`, `MEDIO`, `ALTO`) e `recomendacoes` vêm da R5; `clima` e `aviso` dependem de o Open-Meteo responder |

## Exemplos

### `POST /idosos`

Requisição, sem os limites:

```json
{
  "nome": "Maria Silva",
  "dataNascimento": "1950-03-15"
}
```

Resposta, `201 Created`. A API usou os limites padrão da R1:

```json
{
  "id": 1,
  "nome": "Maria Silva",
  "dataNascimento": "1950-03-15",
  "limiteMinimo": 60,
  "limiteMaximo": 100
}
```

### `POST /medicoes`

Entra só o id do idoso; ele volta completo.

Requisição:

```json
{
  "idosoId": 1,
  "batimentos": 130,
  "dataHoraMedicao": "2026-11-09T07:10:00",
  "emExercicio": false
}
```

Resposta, `201 Created`. 130 passou do limite de 100, então gerou alerta (R1):

```json
{
  "id": 2,
  "idoso": { "id": 1, "nome": "Maria Silva", "dataNascimento": "1950-03-15", "limiteMinimo": 60, "limiteMaximo": 100 },
  "batimentos": 130,
  "dataHoraMedicao": "2026-11-09T07:10:00",
  "emExercicio": false,
  "gerouAlerta": true
}
```

Com `"emExercicio": true`, os mesmos 130 não geram alerta: a Maria tem 76 anos e, em exercício, o limite alto dela é 220 − 76 = 144 (R2).

### `PUT /alertas/1/encerrar`

Requisição:

```json
{
  "providencia": "Liguei para ela, estava bem e tinha subido a escada"
}
```

Resposta, `200 OK`:

```json
{
  "id": 1,
  "medicao": {
    "id": 2,
    "idoso": { "id": 1, "nome": "Maria Silva", "dataNascimento": "1950-03-15", "limiteMinimo": 60, "limiteMaximo": 100 },
    "batimentos": 130,
    "dataHoraMedicao": "2026-11-09T07:10:00",
    "emExercicio": false,
    "gerouAlerta": true
  },
  "tipo": "ALTO",
  "limite": 100,
  "encerrado": true,
  "providencia": "Liguei para ela, estava bem e tinha subido a escada",
  "dataHoraEncerramento": "2026-11-09T09:16:14",
  "avisoFamilia": "Vital Watch: Maria Silva teve 130 batimentos em 09/11 às 07:10, acima do limite de 100. Risco agora: MEDIO. Há 1 alerta(s) em aberto: entrar em contato com o idoso.",
  "familiaAvisadaEm": "2026-11-09T07:10:01"
}
```

## Erros

Todo erro sai no mesmo formato. Este é o `404` de `GET /idosos/999`:

```json
{
  "status": 404,
  "erro": "Not Found",
  "mensagem": "Idoso não encontrado: 999",
  "caminho": "/idosos/999",
  "timestamp": "2026-11-09T09:16:07",
  "campos": []
}
```

No `400` de validação, a lista `campos` traz um item por campo inválido: `{"campo": "nome", "mensagem": "Nome é obrigatório"}`.

Quando uma regra de negócio barra o pedido, o `400` vem com a regra na `mensagem` e `campos` vazio. Este é o de `POST /medicoes` com uma medição repetida:

```json
{
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "R3: já existe uma medição deste idoso com a mesma data e hora",
  "caminho": "/medicoes",
  "timestamp": "2026-11-09T09:16:08",
  "campos": []
}
```

| Status | Quando acontece neste projeto |
|---|---|
| `400` | JSON ilegível ou campo inválido no DTO de entrada, inclusive encerrar um alerta sem dizer o que foi feito (R4) |
| `400` | Regra R1 (mínimo não é menor que o máximo), R3 (medição repetida), R4 (alerta já encerrado) ou R6 (exclusão ou alteração que apagaria histórico) violada. A `mensagem` explica a regra |
| `400` | Parâmetro da URL com tipo errado (`?encerrado=talvez`), período invertido (`de` depois de `ate`), ordenação por campo que não existe, ou latitude/longitude fora do planeta |
| `404` | Id de idoso, medição ou alerta que não existe |

O Open-Meteo fora do ar **não** vira erro: `GET /idosos/{id}/clima` responde `200` sem o clima e com o `aviso`.
