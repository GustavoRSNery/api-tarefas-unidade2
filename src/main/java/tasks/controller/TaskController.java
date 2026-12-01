package tasks.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tasks.dto.ErrorResponse;
import tasks.dto.TaskRequest;
import tasks.dto.TaskResponse;
import tasks.model.Priority;
import tasks.model.TaskStatus;
import tasks.service.TaskService;

import java.net.URI;
import java.util.List;

import static tasks.controller.ApiExamples.BAD_ID;
import static tasks.controller.ApiExamples.BAD_PARAM;
import static tasks.controller.ApiExamples.CONFLICT;
import static tasks.controller.ApiExamples.MALFORMED_JSON;
import static tasks.controller.ApiExamples.NOT_FOUND;
import static tasks.controller.ApiExamples.TASK;
import static tasks.controller.ApiExamples.TASK_LIST;
import static tasks.controller.ApiExamples.UNSUPPORTED_MEDIA;
import static tasks.controller.ApiExamples.VALIDATION_ERROR;

/** RESTful task controller: plural resource, the HTTP verb defines the operation. */
@Tag(name = "Tarefas", description = "CRUD de tarefas pessoais")
@RestController
@RequestMapping(path = "/api/tarefas", produces = MediaType.APPLICATION_JSON_VALUE)
public class TaskController {

	private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

	private final TaskService service;

	public TaskController(TaskService service) {
		this.service = service;
	}

	@Operation(summary = "Lista as tarefas", description = "Filtros opcionais por status e prioridade. Ordenado por id.")
	@ApiResponse(responseCode = "200", description = "Lista (pode ser vazia)",
			headers = @Header(name = "X-Total-Count", description = "Quantidade de tarefas devolvidas"),
			content = @Content(mediaType = JSON, array = @ArraySchema(schema = @Schema(implementation = TaskResponse.class)),
					examples = @ExampleObject(value = TASK_LIST)))
	@ApiResponse(responseCode = "400", description = "Filtro com valor invalido",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = BAD_PARAM)))
	@GetMapping
	public ResponseEntity<List<TaskResponse>> list(
			@Parameter(description = "Filtra por status") @RequestParam(required = false) TaskStatus status,
			@Parameter(description = "Filtra por prioridade") @RequestParam(required = false) Priority priority) {
		List<TaskResponse> tasks = service.list(status, priority);
		return ResponseEntity.ok()
				.header("X-Total-Count", String.valueOf(tasks.size()))
				.body(tasks);
	}

	@Operation(summary = "Busca uma tarefa pelo id")
	@ApiResponse(responseCode = "200", description = "Tarefa encontrada",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = TaskResponse.class),
					examples = @ExampleObject(value = TASK)))
	@ApiResponse(responseCode = "400", description = "id nao numerico",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = BAD_ID)))
	@ApiResponse(responseCode = "404", description = "Tarefa nao existe",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = NOT_FOUND)))
	@GetMapping("/{id}")
	public TaskResponse get(@Parameter(description = "Id da tarefa", example = "1") @PathVariable Long id) {
		return service.get(id);
	}

	@Operation(summary = "Cria uma tarefa",
			description = "status e priority sao opcionais (padrao PENDING e MEDIUM). Responde 201 com o header Location.")
	@ApiResponse(responseCode = "201", description = "Tarefa criada",
			headers = @Header(name = "Location", description = "URL da tarefa criada"),
			content = @Content(mediaType = JSON, schema = @Schema(implementation = TaskResponse.class),
					examples = @ExampleObject(value = TASK)))
	@ApiResponse(responseCode = "400", description = "Validacao, JSON malformado, enum/data invalidos ou campo nao permitido",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class), examples = {
					@ExampleObject(name = "validacao", value = VALIDATION_ERROR),
					@ExampleObject(name = "enum invalido", value = MALFORMED_JSON)}))
	@ApiResponse(responseCode = "409", description = "Titulo ja usado por outra tarefa",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = CONFLICT)))
	@ApiResponse(responseCode = "415", description = "Content-Type diferente de application/json",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = UNSUPPORTED_MEDIA)))
	@PostMapping(consumes = JSON)
	public ResponseEntity<TaskResponse> create(@Valid @RequestBody TaskRequest req) {
		TaskResponse created = service.create(req);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(created.id()).toUri();
		return ResponseEntity.created(location).body(created);
	}

	@Operation(summary = "Atualiza uma tarefa (substituicao completa)",
			description = "title, status e priority sao obrigatorios. Campos opcionais omitidos ficam vazios.")
	@ApiResponse(responseCode = "200", description = "Tarefa atualizada",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = TaskResponse.class),
					examples = @ExampleObject(value = TASK)))
	@ApiResponse(responseCode = "400", description = "Validacao (inclui status/priority ausentes) ou JSON invalido",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = VALIDATION_ERROR)))
	@ApiResponse(responseCode = "404", description = "Tarefa nao existe",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = NOT_FOUND)))
	@ApiResponse(responseCode = "409", description = "Titulo pertence a outra tarefa",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = CONFLICT)))
	@ApiResponse(responseCode = "415", description = "Content-Type diferente de application/json",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = UNSUPPORTED_MEDIA)))
	@PutMapping(path = "/{id}", consumes = JSON)
	public TaskResponse update(@Parameter(description = "Id da tarefa", example = "1") @PathVariable Long id,
			@Validated({Default.class, TaskRequest.OnUpdate.class}) @RequestBody TaskRequest req) {
		return service.update(id, req);
	}

	@Operation(summary = "Exclui uma tarefa")
	@ApiResponse(responseCode = "204", description = "Tarefa excluida (sem corpo)")
	@ApiResponse(responseCode = "400", description = "id nao numerico",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = BAD_ID)))
	@ApiResponse(responseCode = "404", description = "Tarefa nao existe",
			content = @Content(mediaType = JSON, schema = @Schema(implementation = ErrorResponse.class),
					examples = @ExampleObject(value = NOT_FOUND)))
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@Parameter(description = "Id da tarefa", example = "1") @PathVariable Long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}
}
