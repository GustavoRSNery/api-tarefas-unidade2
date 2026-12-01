# API de Tarefas Pessoais

API RESTful em **Spring Boot 4.2 / Java 21** para criar, listar, atualizar e excluir tarefas pessoais.
Os dados ficam em um banco H2 em memória.

| Documento | Conteúdo |
|-----------|----------|
| **[docs/API.md](docs/API.md)** | Referência completa: cada endpoint, parâmetros, regras de validação, exemplos de requisição e de resposta para cada código, e exemplos com curl |
| **Swagger UI** em `http://localhost:8080/docs` | Documentação interativa gerada do código (OpenAPI 3), com exemplos por código de resposta e botão "Try it out" |
| `http://localhost:8080/v3/api-docs` | Especificação OpenAPI em JSON (importável no Postman e no Insomnia) |
| [docs/api-tarefas.postman_collection.json](docs/api-tarefas.postman_collection.json) | Coleção Postman/Insomnia com um caso de sucesso e de falha por operação |

## Como executar

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

- **Tela:** `http://localhost:8080/`, uma página simples (HTML e JS puro, em `src/main/resources/static`) que lista, filtra, cria, edita e exclui tarefas, mostra os erros da API e exibe a última requisição HTTP com status, headers e corpo
- API: `http://localhost:8080/api/tarefas`
- Swagger UI: `http://localhost:8080/docs`
- Console do banco: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:tarefas`, usuário `sa`, sem senha)

## Endpoints (resumo)

| Método   | Endpoint             | Descrição                          | Sucesso          | Falhas                     |
|----------|----------------------|------------------------------------|------------------|----------------------------|
| `GET`    | `/api/tarefas`       | Lista (filtros `status`, `priority`) | `200`          | `400`                      |
| `GET`    | `/api/tarefas/{id}`  | Busca uma tarefa                   | `200`            | `400`, `404`               |
| `POST`   | `/api/tarefas`       | Cria                               | `201` + Location | `400`, `409`, `415`        |
| `PUT`    | `/api/tarefas/{id}`  | Atualiza (substituição completa)   | `200`            | `400`, `404`, `409`, `415` |
| `DELETE` | `/api/tarefas/{id}`  | Exclui                             | `204`            | `400`, `404`               |

Qualquer endpoint pode responder `405` (método não suportado), `406` (formato de resposta não JSON) ou `500`.
Os detalhes de cada um estão em [docs/API.md](docs/API.md).

## Arquitetura

```
src/main/java/tasks/
  TasksApplication.java
  controller/  TaskController, ApiExamples   HTTP <-> serviço (sem regra de negócio) + anotações OpenAPI
  service/     TaskService                   regras de negócio e transações
  repository/  TaskRepository                acesso a dados (Spring Data JPA)
  model/       Task, TaskStatus, Priority    entidade JPA e enums
  dto/         TaskRequest, TaskResponse,    contratos de entrada e saída; a entidade nunca é exposta
               ErrorResponse
  exception/   GlobalExceptionHandler,       toda exceção vira o mesmo JSON de erro
               TaskNotFoundException,
               DuplicateTitleException
  config/      OpenApiConfig                 metadados do Swagger
```

## Boas práticas e segurança aplicadas

- **REST:** recurso no plural (`/api/tarefas`), sem verbos na URL; a operação vem do método HTTP. Os códigos de status são os corretos para cada caso, como `201` com `Location` e `204` sem corpo.
- **DTOs:** o cliente nunca manipula a entidade. Um campo desconhecido, como `id` ou `createdAt`, é recusado com `400`, o que protege contra *mass assignment*.
- **Bean Validation:** limites de tamanho e data não passada. Um grupo de validação (`TaskRequest.OnUpdate`) torna `status` e `priority` obrigatórios só no PUT.
- **Integridade:** os títulos são normalizados (`strip`) e não podem se repetir, sem diferenciar maiúsculas de minúsculas (`409`).
- **Erros sem vazamento:** um único `GlobalExceptionHandler`. O cliente nunca recebe stack trace, e a causa de um `500` fica só no log.
- **Exposição restrita:** o servidor escuta só em `127.0.0.1`, porque a API não tem autenticação.
- **Transações:** `@Transactional` no serviço, com leituras `readOnly`; `open-in-view` desligado.

## Testes

### Automatizados (JUnit + MockMvc)

`./mvnw test` roda 27 testes: 24 de integração dos endpoints, 1 da tela, 1 da especificação OpenAPI e 1 de contexto.

| Operação | Sucesso                                    | Falha                                                                          |
|----------|--------------------------------------------|--------------------------------------------------------------------------------|
| POST     | 201 + Location + valores padrão + `strip`  | 400 campos, sem título, JSON malformado, enum inválido, data em formato errado, campo `id`; 409; 415 |
| GET      | lista vazia, filtros, busca por id         | 400 filtro inválido, 400 id não numérico, 404                                  |
| PUT      | atualização, manter o próprio título       | 400 sem status/priority, 404, 409                                              |
| DELETE   | 204 e depois 404                           | 404                                                                            |
| Geral    | `/v3/api-docs` descreve cada operação      | 405, 404 endpoint inexistente                                                  |

### Esteira de testes (com ou sem Postman)

Um único comando roda os testes JUnit e a coleção Postman. Ele sobe a API sozinho e a derruba no final:

```powershell
.\scripts\testes.ps1              # Windows
```
```bash
./scripts/testes.sh               # Linux / macOS / Git Bash
```

| Opção (ps1 / sh)                 | Efeito                                                     |
|----------------------------------|------------------------------------------------------------|
| `-SoJUnit` / `--so-junit`        | só os testes JUnit                                          |
| `-SoPostman` / `--so-postman`    | só a coleção Postman                                        |
| `-Newman` / `--newman`           | usa o newman mesmo com o Postman CLI instalado              |
| `-Porta 18080` / `PORTA=18080`   | porta usada durante os testes (padrão 18080)                |

O script escolhe o executor da coleção pelo que encontra instalado:

1. **Postman CLI (`postman`)**: roda `postman collection run`. Se ainda não houver sessão, chama `postman login`,
   e **você digita a sua credencial no próprio CLI**. O script não lê, não recebe por parâmetro e não grava credenciais.
   Ele também informa se o aplicativo Postman está instalado.
2. **Sem o Postman CLI, mas com Node**: roda a mesma coleção com o [newman](https://github.com/postmanlabs/newman) (`npx newman@6.2.1`), que não precisa de conta.
3. **Sem Node**: roda só os testes JUnit, que já cobrem todos os endpoints.

Os relatórios ficam em `target/surefire-reports/` (JUnit) e em `target/postman/junit.xml` (coleção).

### Integração contínua

`.github/workflows/testes.yml` roda a mesma esteira no GitHub Actions a cada push e pull request:
`mvnw verify` e depois a coleção via newman, sem nenhuma conta. Os relatórios ficam anexados à execução.
