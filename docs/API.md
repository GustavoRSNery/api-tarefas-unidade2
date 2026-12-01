# Referência da API de Tarefas Pessoais

> Versão 1.0.0. Esta referência descreve o mesmo contrato que o Swagger UI mostra em `/docs`
> (especificação em `/v3/api-docs`). Os dois são verificados pelos testes automatizados.

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Modelo de dados](#2-modelo-de-dados)
3. [Formato de erro](#3-formato-de-erro)
4. [Endpoints](#4-endpoints)
   - [GET /api/tarefas](#41-get-apitarefas--listar)
   - [GET /api/tarefas/{id}](#42-get-apitarefasid--buscar)
   - [POST /api/tarefas](#43-post-apitarefas--criar)
   - [PUT /api/tarefas/{id}](#44-put-apitarefasid--atualizar)
   - [DELETE /api/tarefas/{id}](#45-delete-apitarefasid--excluir)
5. [Erros comuns a todos os endpoints](#5-erros-comuns-a-todos-os-endpoints)
6. [Tabela geral de códigos](#6-tabela-geral-de-códigos)
7. [Fluxo completo com curl](#7-fluxo-completo-com-curl)

---

## 1. Visão geral

| Item | Valor |
|------|-------|
| URL base | `http://localhost:8080` |
| Recurso | `/api/tarefas` |
| Formato | JSON (`application/json`, UTF-8) na entrada e na saída |
| Autenticação | nenhuma. Por isso o servidor escuta apenas em `127.0.0.1` |
| Datas | `dueDate` no formato `AAAA-MM-DD`; `createdAt`/`updatedAt` em ISO-8601 com fuso (`2026-11-30T22:10:00-03:00`) |
| Campos desconhecidos | recusados com `400`. Não é possível enviar `id`, `createdAt`, `updatedAt` nem `overdue` |
| Mensagens | em português, sem acentos |

Convenções REST seguidas:
- recurso no plural e sem verbos na URL; a operação vem do método HTTP;
- `201 Created` com header `Location` na criação, e `204 No Content` sem corpo na exclusão;
- `PUT` substitui todos os campos editáveis; não existe atualização parcial (`PATCH` responde `405`);
- todo erro segue o mesmo formato ([seção 3](#3-formato-de-erro)).

## 2. Modelo de dados

### 2.1 Tarefa (resposta — `TaskResponse`)

| Campo         | Tipo                 | Descrição |
|---------------|----------------------|-----------|
| `id`          | inteiro              | Identificador gerado pelo servidor |
| `title`       | texto                | Título (único, sem espaços nas pontas) |
| `description` | texto ou `null`      | Detalhes da tarefa |
| `status`      | enum `TaskStatus`    | `PENDING`, `IN_PROGRESS` ou `DONE` |
| `priority`    | enum `Priority`      | `LOW`, `MEDIUM` ou `HIGH` |
| `dueDate`     | data ou `null`       | Data limite |
| `overdue`     | booleano             | `true` se `dueDate` já passou e o status não é `DONE` (calculado) |
| `createdAt`   | data/hora            | Momento da criação |
| `updatedAt`   | data/hora            | Momento da última alteração |

### 2.2 Entrada (`TaskRequest`) e regras de validação

| Campo         | Obrigatório no POST | Obrigatório no PUT | Regras |
|---------------|:-------------------:|:------------------:|--------|
| `title`       | sim | sim | 3 a 100 caracteres, sem contar os espaços nas pontas, que são removidos. Único na base, sem diferenciar maiúsculas de minúsculas |
| `description` | não | não | até 500 caracteres; vazio ou só espaços vira `null` |
| `status`      | não (padrão `PENDING`) | **sim** | um dos valores do enum |
| `priority`    | não (padrão `MEDIUM`)  | **sim** | um dos valores do enum |
| `dueDate`     | não | não | `AAAA-MM-DD`, hoje ou futura |

Mensagens de validação devolvidas em `fields[].reason`:

| Campo | Situação | `reason` |
|-------|----------|----------|
| `title` | ausente ou em branco | `o titulo e obrigatorio` |
| `title` | menos de 3 ou mais de 100 caracteres | `o titulo deve ter entre 3 e 100 caracteres` |
| `description` | mais de 500 caracteres | `a descricao deve ter no maximo 500 caracteres` |
| `status` | ausente no PUT | `o status e obrigatorio na atualizacao` |
| `priority` | ausente no PUT | `a prioridade e obrigatoria na atualizacao` |
| `dueDate` | data no passado | `a data limite nao pode estar no passado` |

## 3. Formato de erro

Todo erro, de qualquer endpoint, tem este formato (`ErrorResponse`):

```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Dados da tarefa invalidos",
  "path": "/api/tarefas",
  "fields": [
    { "field": "dueDate", "reason": "a data limite nao pode estar no passado" },
    { "field": "title",   "reason": "o titulo deve ter entre 3 e 100 caracteres" }
  ]
}
```

| Campo       | Descrição |
|-------------|-----------|
| `timestamp` | quando o erro ocorreu |
| `status`    | código HTTP, repetido no corpo |
| `error`     | nome padrão do código HTTP |
| `message`   | explicação legível, quando possível com a correção (valores aceitos, formato esperado) |
| `path`      | caminho da requisição |
| `fields`    | **só em erros de validação**: um item por campo inválido, em ordem alfabética |

---

## 4. Endpoints

### 4.1 `GET /api/tarefas` — listar

Lista as tarefas, ordenadas por `id`.

**Parâmetros de query** (todos opcionais e combináveis):

| Parâmetro  | Tipo | Valores                       | Exemplo |
|------------|------|-------------------------------|---------|
| `status`   | enum | `PENDING`, `IN_PROGRESS`, `DONE` | `?status=PENDING` |
| `priority` | enum | `LOW`, `MEDIUM`, `HIGH`       | `?priority=HIGH` |

**Headers de resposta:** `X-Total-Count`, a quantidade de tarefas devolvidas.

#### `200 OK`

```http
GET /api/tarefas?status=PENDING&priority=HIGH
```
```json
[
  {
    "id": 1,
    "title": "Estudar Spring",
    "description": "Unidade 2 - controladores",
    "status": "PENDING",
    "priority": "HIGH",
    "dueDate": "2030-12-10",
    "overdue": false,
    "createdAt": "2026-11-30T22:10:00-03:00",
    "updatedAt": "2026-11-30T22:10:00-03:00"
  }
]
```
Sem resultados, a resposta é `[]` com `X-Total-Count: 0`, e não `404`.

#### `400 Bad Request`: filtro com valor inválido

```http
GET /api/tarefas?status=XYZ
```
```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Valor 'XYZ' invalido para o parametro 'status'. Valores aceitos: [PENDING, IN_PROGRESS, DONE]",
  "path": "/api/tarefas"
}
```

---

### 4.2 `GET /api/tarefas/{id}` — buscar

**Parâmetro de caminho:** `id` (inteiro), o identificador da tarefa.

#### `200 OK`

```http
GET /api/tarefas/1
```
Corpo: uma tarefa no mesmo formato de um item da listagem.

#### `400 Bad Request`: id não numérico

```http
GET /api/tarefas/abc
```
```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Valor 'abc' invalido para o parametro 'id'",
  "path": "/api/tarefas/abc"
}
```

#### `404 Not Found`: tarefa inexistente

```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 404,
  "error": "Not Found",
  "message": "Tarefa com id 9 nao encontrada",
  "path": "/api/tarefas/9"
}
```

---

### 4.3 `POST /api/tarefas` — criar

**Headers de requisição:** `Content-Type: application/json`

**Corpo:** `TaskRequest` ([seção 2.2](#22-entrada-taskrequest-e-regras-de-validação)). Só `title` é obrigatório.

```json
{
  "title": "Estudar Spring",
  "description": "Unidade 2 - controladores",
  "priority": "HIGH",
  "dueDate": "2030-12-10"
}
```

#### `201 Created`

Headers: `Location: http://localhost:8080/api/tarefas/1`

```json
{
  "id": 1,
  "title": "Estudar Spring",
  "description": "Unidade 2 - controladores",
  "status": "PENDING",
  "priority": "HIGH",
  "dueDate": "2030-12-10",
  "overdue": false,
  "createdAt": "2026-11-30T22:10:00-03:00",
  "updatedAt": "2026-11-30T22:10:00-03:00"
}
```

#### `400 Bad Request`

| Causa | Exemplo de corpo enviado | `message` |
|-------|--------------------------|-----------|
| Validação | `{"title":"ab","dueDate":"2000-01-01"}` | `Dados da tarefa invalidos` (+ `fields`, ver [seção 3](#3-formato-de-erro)) |
| Título ausente | `{}` | `Dados da tarefa invalidos` (+ `fields: [{title, "o titulo e obrigatorio"}]`) |
| JSON malformado | `{"title":` | `Corpo da requisicao ausente ou JSON malformado` |
| Enum inválido | `{"title":"X1X","status":"FEITO"}` | `Valor invalido para o campo 'status'. Valores aceitos: [PENDING, IN_PROGRESS, DONE]` |
| Data em formato errado | `{"title":"X1X","dueDate":"10/12/2030"}` | `Valor invalido para o campo 'dueDate'. Formato esperado: AAAA-MM-DD` |
| Campo não permitido | `{"id":99,"title":"X1X"}` | `Campo nao permitido: 'id'` |

#### `409 Conflict`: título já existe

Enviar `{"title":"ESTUDAR SPRING"}` quando já existe "Estudar Spring":

```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 409,
  "error": "Conflict",
  "message": "Ja existe uma tarefa com o titulo 'ESTUDAR SPRING'",
  "path": "/api/tarefas"
}
```

#### `415 Unsupported Media Type`

Enviar com `Content-Type: text/plain`:

```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 415,
  "error": "Unsupported Media Type",
  "message": "Content-Type nao suportado. Use application/json",
  "path": "/api/tarefas"
}
```

---

### 4.4 `PUT /api/tarefas/{id}` — atualizar

Substituição completa: `title`, `status` e `priority` são obrigatórios. Um campo opcional omitido
(`description` ou `dueDate`) **fica vazio**.

**Parâmetro de caminho:** `id` (inteiro). **Headers:** `Content-Type: application/json`

```json
{
  "title": "Estudar Spring Boot",
  "description": "Unidade 2 - tratamento de erros",
  "status": "IN_PROGRESS",
  "priority": "HIGH",
  "dueDate": "2030-12-15"
}
```

#### `200 OK`

Corpo: a tarefa atualizada. `updatedAt` muda e `createdAt` continua igual.

#### `400 Bad Request`

Aceita as mesmas causas do POST e mais uma: `status` ou `priority` ausentes.

```json
{
  "timestamp": "2026-11-30T22:15:42-03:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Dados da tarefa invalidos",
  "path": "/api/tarefas/1",
  "fields": [
    { "field": "priority", "reason": "a prioridade e obrigatoria na atualizacao" },
    { "field": "status",   "reason": "o status e obrigatorio na atualizacao" }
  ]
}
```

#### `404 Not Found`: tarefa inexistente
Mesmo formato do [GET por id](#404-not-found-tarefa-inexistente).

#### `409 Conflict`: o título pertence a **outra** tarefa
Manter o próprio título é permitido e responde `200`.

#### `415 Unsupported Media Type`
Mesmo formato do POST.

---

### 4.5 `DELETE /api/tarefas/{id}` — excluir

**Parâmetro de caminho:** `id` (inteiro).

#### `204 No Content`
Sem corpo. Um `GET` posterior no mesmo `id` responde `404`.

#### `400 Bad Request`: id não numérico
#### `404 Not Found`: tarefa inexistente (inclui excluir duas vezes)

---

## 5. Erros comuns a todos os endpoints

| Código | Quando | `message` |
|--------|--------|-----------|
| `404` | URL que não existe (ex.: `/api/inexistente`) | `Endpoint nao encontrado` |
| `405` | método não suportado (ex.: `PATCH /api/tarefas/1`) | `Metodo PATCH nao suportado neste endpoint. Metodos aceitos: [GET, PUT, DELETE]` |
| `406` | `Accept` pede algo que não é JSON (ex.: `Accept: application/xml`) | `Esta API responde apenas application/json` |
| `500` | falha inesperada no servidor | `Erro interno no servidor. Tente novamente mais tarde.` (sem detalhes internos; a causa vai para o log) |

## 6. Tabela geral de códigos

| Código | Significado | GET lista | GET id | POST | PUT | DELETE |
|--------|-------------|:---------:|:------:|:----:|:---:|:------:|
| `200` | OK | ✔ | ✔ | | ✔ | |
| `201` | Criado (+ `Location`) | | | ✔ | | |
| `204` | Excluído, sem corpo | | | | | ✔ |
| `400` | Requisição inválida | ✔ | ✔ | ✔ | ✔ | ✔ |
| `404` | Não encontrado | | ✔ | | ✔ | ✔ |
| `405` | Método não suportado | ✔ | ✔ | ✔ | ✔ | ✔ |
| `406` | Formato de resposta não aceito | ✔ | ✔ | ✔ | ✔ | ✔ |
| `409` | Título duplicado | | | ✔ | ✔ | |
| `415` | Content-Type inválido | | | ✔ | ✔ | |
| `500` | Erro interno | ✔ | ✔ | ✔ | ✔ | ✔ |

## 7. Fluxo completo com curl

```bash
B=http://localhost:8080/api/tarefas

# criar (201 + Location)
curl -i -X POST $B -H "Content-Type: application/json" \
  -d '{"title":"Estudar Spring","priority":"HIGH","dueDate":"2030-12-10"}'

# listar e filtrar (200 + X-Total-Count)
curl -i "$B?status=PENDING&priority=HIGH"

# buscar (200)
curl $B/1

# atualizar (200)
curl -X PUT $B/1 -H "Content-Type: application/json" \
  -d '{"title":"Estudar Spring Boot","status":"IN_PROGRESS","priority":"HIGH"}'

# erros: 409, 400 e 404
curl -X POST $B -H "Content-Type: application/json" -d '{"title":"estudar spring boot"}'
curl -X POST $B -H "Content-Type: application/json" -d '{"title":"ab","dueDate":"2000-01-01"}'
curl $B/999

# excluir (204) e confirmar (404)
curl -i -X DELETE $B/1
curl -i $B/1
```

No Windows PowerShell, use `curl.exe`, ou importe a coleção `docs/api-tarefas.postman_collection.json`.
