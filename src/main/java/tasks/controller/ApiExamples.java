package tasks.controller;

/** JSON examples shown in Swagger for each response code. */
final class ApiExamples {

	private ApiExamples() {
	}

	static final String TASK = """
			{"id":1,"title":"Estudar Spring","description":"Unidade 2 - controladores","status":"PENDING",
			 "priority":"HIGH","dueDate":"2030-12-10","overdue":false,
			 "createdAt":"2026-11-30T22:10:00-03:00","updatedAt":"2026-11-30T22:10:00-03:00"}""";

	static final String TASK_LIST = "[" + TASK + "]";

	static final String VALIDATION_ERROR = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":400,"error":"Bad Request",
			 "message":"Dados da tarefa invalidos","path":"/api/tarefas",
			 "fields":[{"field":"dueDate","reason":"a data limite nao pode estar no passado"},
			           {"field":"title","reason":"o titulo deve ter entre 3 e 100 caracteres"}]}""";

	static final String MALFORMED_JSON = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":400,"error":"Bad Request",
			 "message":"Valor invalido para o campo 'status'. Valores aceitos: [PENDING, IN_PROGRESS, DONE]",
			 "path":"/api/tarefas"}""";

	static final String BAD_PARAM = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":400,"error":"Bad Request",
			 "message":"Valor 'XYZ' invalido para o parametro 'status'. Valores aceitos: [PENDING, IN_PROGRESS, DONE]",
			 "path":"/api/tarefas"}""";

	static final String BAD_ID = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":400,"error":"Bad Request",
			 "message":"Valor 'abc' invalido para o parametro 'id'","path":"/api/tarefas/abc"}""";

	static final String NOT_FOUND = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":404,"error":"Not Found",
			 "message":"Tarefa com id 9 nao encontrada","path":"/api/tarefas/9"}""";

	static final String CONFLICT = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":409,"error":"Conflict",
			 "message":"Ja existe uma tarefa com o titulo 'Estudar Spring'","path":"/api/tarefas"}""";

	static final String UNSUPPORTED_MEDIA = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":415,"error":"Unsupported Media Type",
			 "message":"Content-Type nao suportado. Use application/json","path":"/api/tarefas"}""";

	static final String SERVER_ERROR = """
			{"timestamp":"2026-11-30T22:15:42-03:00","status":500,"error":"Internal Server Error",
			 "message":"Erro interno no servidor. Tente novamente mais tarde.","path":"/api/tarefas"}""";
}
