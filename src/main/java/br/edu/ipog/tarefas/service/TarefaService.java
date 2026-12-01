package br.edu.ipog.tarefas.service;

import br.edu.ipog.tarefas.dto.TarefaRequest;
import br.edu.ipog.tarefas.dto.TarefaResponse;
import br.edu.ipog.tarefas.exception.TarefaNaoEncontradaException;
import br.edu.ipog.tarefas.exception.TituloDuplicadoException;
import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import br.edu.ipog.tarefas.model.Tarefa;
import br.edu.ipog.tarefas.repository.TarefaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Regras de negocio das tarefas. O controlador so traduz HTTP; tudo o que e regra fica aqui.
 */
@Service
public class TarefaService {

	private final TarefaRepository repository;

	public TarefaService(TarefaRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public List<TarefaResponse> listar(StatusTarefa status, Prioridade prioridade) {
		return repository.filtrar(status, prioridade).stream().map(TarefaResponse::de).toList();
	}

	@Transactional(readOnly = true)
	public TarefaResponse buscar(Long id) {
		return TarefaResponse.de(obter(id));
	}

	@Transactional
	public TarefaResponse criar(TarefaRequest req) {
		String titulo = req.titulo().strip();
		if (repository.existsByTituloIgnoreCase(titulo)) {
			throw new TituloDuplicadoException(titulo);
		}
		Tarefa tarefa = new Tarefa();
		aplicar(tarefa, req, titulo);
		tarefa.setStatus(req.status() != null ? req.status() : StatusTarefa.PENDENTE);
		tarefa.setPrioridade(req.prioridade() != null ? req.prioridade() : Prioridade.MEDIA);
		return TarefaResponse.de(repository.save(tarefa));
	}

	@Transactional
	public TarefaResponse atualizar(Long id, TarefaRequest req) {
		Tarefa tarefa = obter(id);
		String titulo = req.titulo().strip();
		if (repository.existsByTituloIgnoreCaseAndIdNot(titulo, id)) {
			throw new TituloDuplicadoException(titulo);
		}
		aplicar(tarefa, req, titulo);
		tarefa.setStatus(req.status());
		tarefa.setPrioridade(req.prioridade());
		return TarefaResponse.de(repository.saveAndFlush(tarefa));
	}

	@Transactional
	public void excluir(Long id) {
		repository.delete(obter(id));
	}

	private Tarefa obter(Long id) {
		return repository.findById(id).orElseThrow(() -> new TarefaNaoEncontradaException(id));
	}

	private static void aplicar(Tarefa tarefa, TarefaRequest req, String titulo) {
		tarefa.setTitulo(titulo);
		String descricao = req.descricao() == null ? null : req.descricao().strip();
		tarefa.setDescricao(descricao == null || descricao.isEmpty() ? null : descricao);
		tarefa.setDataLimite(req.dataLimite());
	}
}
