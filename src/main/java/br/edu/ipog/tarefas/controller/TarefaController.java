package br.edu.ipog.tarefas.controller;

import br.edu.ipog.tarefas.dto.TarefaRequest;
import br.edu.ipog.tarefas.dto.TarefaResponse;
import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import br.edu.ipog.tarefas.service.TarefaService;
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

import java.net.URI;
import java.util.List;

/**
 * Controlador RESTful de tarefas. Recurso no plural, verbos HTTP definem a operacao.
 */
@RestController
@RequestMapping(path = "/api/tarefas", produces = MediaType.APPLICATION_JSON_VALUE)
public class TarefaController {

	private final TarefaService service;

	public TarefaController(TarefaService service) {
		this.service = service;
	}

	/** GET /api/tarefas?status=&prioridade= - lista todas, com filtros opcionais. */
	@GetMapping
	public ResponseEntity<List<TarefaResponse>> listar(
			@RequestParam(required = false) StatusTarefa status,
			@RequestParam(required = false) Prioridade prioridade) {
		List<TarefaResponse> tarefas = service.listar(status, prioridade);
		return ResponseEntity.ok()
				.header("X-Total-Count", String.valueOf(tarefas.size()))
				.body(tarefas);
	}

	/** GET /api/tarefas/{id} - busca uma tarefa. */
	@GetMapping("/{id}")
	public TarefaResponse buscar(@PathVariable Long id) {
		return service.buscar(id);
	}

	/** POST /api/tarefas - cria; responde 201 + header Location. */
	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<TarefaResponse> criar(@Valid @RequestBody TarefaRequest req) {
		TarefaResponse criada = service.criar(req);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(criada.id()).toUri();
		return ResponseEntity.created(location).body(criada);
	}

	/** PUT /api/tarefas/{id} - substitui todos os campos editaveis. */
	@PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	public TarefaResponse atualizar(@PathVariable Long id,
			@Validated({Default.class, TarefaRequest.Atualizacao.class}) @RequestBody TarefaRequest req) {
		return service.atualizar(id, req);
	}

	/** DELETE /api/tarefas/{id} - remove; 204 sem corpo. */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> excluir(@PathVariable Long id) {
		service.excluir(id);
		return ResponseEntity.noContent().build();
	}
}
