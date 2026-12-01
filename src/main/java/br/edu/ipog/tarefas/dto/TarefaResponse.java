package br.edu.ipog.tarefas.dto;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import br.edu.ipog.tarefas.model.Tarefa;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Representacao de uma tarefa devolvida ao cliente (a entidade nunca sai do servico).
 */
public record TarefaResponse(
		Long id,
		String titulo,
		String descricao,
		StatusTarefa status,
		Prioridade prioridade,
		LocalDate dataLimite,
		boolean atrasada,
		OffsetDateTime criadaEm,
		OffsetDateTime atualizadaEm) {

	public static TarefaResponse de(Tarefa t) {
		boolean atrasada = t.getDataLimite() != null
				&& t.getStatus() != StatusTarefa.CONCLUIDA
				&& t.getDataLimite().isBefore(LocalDate.now());
		return new TarefaResponse(t.getId(), t.getTitulo(), t.getDescricao(), t.getStatus(),
				t.getPrioridade(), t.getDataLimite(), atrasada, t.getCriadaEm(), t.getAtualizadaEm());
	}
}
