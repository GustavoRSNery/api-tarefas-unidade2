# API de Tarefas Pessoais

API RESTful em **Spring Boot 4.2 / Java 21** para criar, listar, atualizar e excluir tarefas pessoais.
Os dados ficam em um banco H2 em memória.

## Como executar

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

- API: `http://localhost:8080/api/tarefas`
- Console do banco: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:tarefas`, usuário `sa`, sem senha)

Para rodar os testes automatizados (24 testes cobrindo os casos de sucesso e de falha):

```bash
./mvnw test
```

## Arquitetura

O projeto é dividido em camadas, cada uma com uma responsabilidade:

```
controller/   TarefaController         traduz HTTP <-> chamadas de serviço (sem regra de negócio)
service/      TarefaService            regras de negócio e transações
repository/   TarefaRepository         acesso a dados (Spring Data JPA)
model/        Tarefa, StatusTarefa,    entidade JPA e enums do domínio
              Prioridade
dto/          TarefaRequest,           contratos de entrada e saída; a entidade nunca é exposta
              TarefaResponse,
              ErroResponse
exception/    GlobalExceptionHandler   converte toda exceção em um JSON de erro padronizado
```

## Modelo de dados

| Campo          | Tipo                                     | Regras                                                         |
|----------------|------------------------------------------|----------------------------------------------------------------|
| `id`           | número                                   | gerado pelo servidor; não pode ser enviado                      |
| `titulo`       | texto                                    | obrigatório, 3 a 100 caracteres, único (ignora maiúsculas), espaços nas pontas removidos |
| `descricao`    | texto                                    | opcional, até 500 caracteres                                   |
| `status`       | `PENDENTE` \| `EM_ANDAMENTO` \| `CONCLUIDA` | opcional no POST (padrão `PENDENTE`), obrigatório no PUT       |
| `prioridade`   | `BAIXA` \| `MEDIA` \| `ALTA`             | opcional no POST (padrão `MEDIA`), obrigatória no PUT          |
| `dataLimite`   | data `AAAA-MM-DD`                        | opcional; não pode estar no passado                            |
| `atrasada`     | booleano                                 | só na resposta: `true` se passou da data limite e não está concluída |
| `criadaEm`     | data/hora                                | só na resposta, gerada pelo servidor                           |
| `atualizadaEm` | data/hora                                | só na resposta, atualizada a cada alteração                    |

## Endpoints

URL base: `/api/tarefas`. Todas as respostas são `application/json`.

| Método   | Endpoint             | Descrição                    | Sucesso          | Falhas possíveis        |
|----------|----------------------|------------------------------|------------------|-------------------------|
| `GET`    | `/api/tarefas`       | Lista as tarefas (com filtros) | `200 OK`       | `400`                   |
| `GET`    | `/api/tarefas/{id}`  | Busca uma tarefa             | `200 OK`         | `400`, `404`            |
| `POST`   | `/api/tarefas`       | Cria uma tarefa              | `201 Created`    | `400`, `409`, `415`     |
| `PUT`    | `/api/tarefas/{id}`  | Atualiza uma tarefa (completa) | `200 OK`       | `400`, `404`, `409`, `415` |
| `DELETE` | `/api/tarefas/{id}`  | Exclui uma tarefa            | `204 No Content` | `400`, `404`            |

Qualquer endpoint pode responder `405` (método não suportado) ou `500` (erro interno).

### GET `/api/tarefas`

Parâmetros de query (todos opcionais):

| Parâmetro    | Valores                                  |
|--------------|------------------------------------------|
| `status`     | `PENDENTE`, `EM_ANDAMENTO`, `CONCLUIDA`  |
| `prioridade` | `BAIXA`, `MEDIA`, `ALTA`                 |

A resposta é a lista de tarefas, ordenada por `id`. O header `X-Total-Count` informa quantas vieram.

```http
GET /api/tarefas?status=PENDENTE
```
```json
[
  {
    "id": 1,
    "titulo": "Estudar Spring",
    "descricao": "Unidade 2",
    "status": "PENDENTE",
    "prioridade": "MEDIA",
    "dataLimite": "2026-12-10",
    "atrasada": false,
    "criadaEm": "2026-11-30T22:10:00.123-03:00",
    "atualizadaEm": "2026-11-30T22:10:00.123-03:00"
  }
]
```

- `400`: valor de filtro inválido, por exemplo `?status=XYZ`. A mensagem lista os valores aceitos.

### GET `/api/tarefas/{id}`

Path param `id` numérico. Retorna `200` com a tarefa.

- `400`: `id` não numérico (`/api/tarefas/abc`)
- `404`: tarefa não existe

### POST `/api/tarefas`

Header `Content-Type: application/json`.

```json
{
  "titulo": "Estudar Spring",
  "descricao": "Unidade 2",
  "prioridade": "ALTA",
  "dataLimite": "2026-12-10"
}
```

Retorna `201 Created` com a tarefa criada no corpo e o header `Location: /api/tarefas/{id}`.

- `400`: validação (título ausente ou curto, data no passado...), JSON malformado, enum inválido ou campo não permitido (ex.: `id`)
- `409`: já existe uma tarefa com esse título
- `415`: `Content-Type` diferente de `application/json`

### PUT `/api/tarefas/{id}`

Substitui todos os campos editáveis, então `titulo`, `status` e `prioridade` são obrigatórios.
Um campo opcional omitido (`descricao`, `dataLimite`) fica vazio.

```json
{
  "titulo": "Estudar Spring Boot",
  "descricao": "Unidade 2 - controladores",
  "status": "EM_ANDAMENTO",
  "prioridade": "ALTA",
  "dataLimite": "2026-12-15"
}
```

Retorna `200` com a tarefa atualizada.

- `400`: mesmas regras do POST, mais `status` e `prioridade` obrigatórios
- `404`: tarefa não existe
- `409`: o título pertence a **outra** tarefa (manter o próprio título é permitido)
- `415`: `Content-Type` inválido

### DELETE `/api/tarefas/{id}`

Retorna `204 No Content`, sem corpo.

- `400`: `id` não numérico
- `404`: tarefa não existe

## Formato de erro

Todo erro tem o mesmo formato, para o cliente tratar de um jeito só:

```json
{
  "timestamp": "2026-11-30T22:15:42.511-03:00",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Dados da tarefa invalidos",
  "caminho": "/api/tarefas",
  "campos": [
    { "campo": "dataLimite", "motivo": "a data limite nao pode estar no passado" },
    { "campo": "titulo",     "motivo": "o titulo deve ter entre 3 e 100 caracteres" }
  ]
}
```

`campos` só aparece em erros de validação.

| Código | Quando acontece                                                                    |
|--------|------------------------------------------------------------------------------------|
| `400`  | Validação do corpo, JSON malformado, enum/data inválidos, campo não permitido, parâmetro com tipo errado |
| `404`  | Tarefa inexistente ou endpoint inexistente                                        |
| `405`  | Método HTTP não suportado no endpoint (a mensagem lista os aceitos)               |
| `409`  | Título duplicado                                                                   |
| `415`  | `Content-Type` diferente de `application/json`                                     |
| `406`  | Cliente pede um formato de resposta que não é JSON                                 |
| `500`  | Erro inesperado: mensagem genérica, sem stack trace; o detalhe vai só para o log do servidor |

## Boas práticas e segurança aplicadas

- **Endpoints REST:** recurso no plural (`/api/tarefas`), sem verbos na URL; a operação vem do método HTTP.
- **Códigos de status corretos:** `201` com `Location` na criação, `204` na exclusão, `404`, `409`, `415` e outros conforme o caso.
- **DTOs:** o cliente nunca manipula a entidade. Enviar `id`, `criadaEm` ou qualquer campo desconhecido é rejeitado com `400` (proteção contra *mass assignment*).
- **Bean Validation:** tamanhos máximos protegem o banco, e um grupo de validação (`TarefaRequest.Atualizacao`) torna `status` e `prioridade` obrigatórios só no PUT.
- **Integridade:** títulos são normalizados (`strip`) e não podem se repetir, sem diferenciar maiúsculas de minúsculas.
- **Erros sem vazamento:** stack traces e mensagens internas nunca chegam ao cliente (`server.error.include-stacktrace=never` e o handler de `500`).
- **Exposição restrita:** o servidor escuta só em `127.0.0.1`, porque a API não tem autenticação.
- **Transações:** `@Transactional` no serviço, com leituras `readOnly`; `open-in-view` desligado.

## Testes

### Automatizados

`src/test/java/.../controller/TarefaControllerTest.java` tem 23 testes de integração com MockMvc, mais o teste de contexto. Eles cobrem:

| Operação | Sucesso                                   | Falha                                                                   |
|----------|-------------------------------------------|-------------------------------------------------------------------------|
| POST     | 201 + Location + valores padrão + `strip` | 400 campos, 400 sem título, 400 JSON malformado, 400 enum, 400 campo `id`, 409, 415 |
| GET      | lista vazia, filtros, busca por id        | 400 filtro inválido, 400 id não numérico, 404                           |
| PUT      | atualização, manter o próprio título      | 400 sem status/prioridade, 404, 409                                     |
| DELETE   | 204 e depois 404                          | 404                                                                     |
| Geral    |                                           | 405 método não suportado, 404 endpoint inexistente                      |

### Manuais (Postman / Insomnia)

Importe `docs/api-tarefas.postman_collection.json` no Postman ou no Insomnia (os dois aceitam esse formato).
A coleção traz uma requisição para cada caso de sucesso e de falha acima (20 requisições, 24 asserções).
A criação guarda o `id` na variável `{{id}}`.

## Esteira de testes (com ou sem Postman)

Um único comando roda os testes JUnit e a coleção Postman, sobe a API sozinho e a derruba no final:

```powershell
.\scripts\testes.ps1              # Windows
```
```bash
./scripts/testes.sh               # Linux / macOS / Git Bash
```

| Opção (ps1 / sh)            | Efeito                                                    |
|-----------------------------|-----------------------------------------------------------|
| `-SoJUnit` / `--so-junit`   | só os testes JUnit                                         |
| `-SoPostman` / `--so-postman` | só a coleção Postman                                     |
| `-Newman` / `--newman`      | usa o newman mesmo com o Postman CLI instalado             |
| `-Porta 18080` / `PORTA=18080` | porta usada para subir a API durante os testes (padrão 18080) |

O script escolhe o executor da coleção pelo que encontra instalado:

1. **Postman CLI (`postman`)**: roda `postman collection run`. Se ainda não houver sessão, chama `postman login`
   e **você digita a sua credencial no próprio CLI**. O script não lê, não recebe por parâmetro e não grava credenciais.
   Ele também informa se o aplicativo Postman está instalado.
2. **Sem o Postman CLI, mas com Node**: roda a mesma coleção com o [newman](https://github.com/postmanlabs/newman)
   (`npx newman@6.2.1`), que não precisa de conta.
3. **Sem Node**: roda só os testes JUnit, que já cobrem todos os endpoints.

Os relatórios ficam em `target/surefire-reports/` (JUnit) e em `target/postman/junit.xml` (coleção).

### Integração contínua

`.github/workflows/testes.yml` roda a mesma esteira no GitHub Actions a cada push e pull request:
`mvnw verify` e depois a coleção via newman, sem nenhuma conta. Os relatórios ficam anexados à execução.
