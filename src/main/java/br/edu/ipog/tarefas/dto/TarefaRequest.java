package br.edu.ipog.tarefas.dto;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corpo aceito em POST e PUT de /api/tarefas.
 * <p>
 * No POST, {@code status} e {@code prioridade} sao opcionais (padrao PENDENTE e MEDIA).
 * No PUT a substituicao e completa, entao os dois passam a ser obrigatorios
 * (grupo de validacao {@link Atualizacao}).
 */
public record TarefaRequest(

		@NotBlank(message = "o titulo e obrigatorio")
		@Size(min = 3, max = 100, message = "o titulo deve ter entre 3 e 100 caracteres")
		String titulo,

		@Size(max = 500, message = "a descricao deve ter no maximo 500 caracteres")
		String descricao,

		@NotNull(groups = Atualizacao.class, message = "o status e obrigatorio na atualizacao")
		StatusTarefa status,

		@NotNull(groups = Atualizacao.class, message = "a prioridade e obrigatoria na atualizacao")
		Prioridade prioridade,

		@FutureOrPresent(message = "a data limite nao pode estar no passado")
		LocalDate dataLimite) {

	/** Grupo de validacao usado apenas no PUT. */
	public interface Atualizacao {
	}
}
