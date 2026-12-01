package tasks.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tasks.model.Priority;
import tasks.model.TaskStatus;

import java.time.LocalDate;

/**
 * Body accepted by POST and PUT /api/tarefas.
 * POST: status and priority are optional (defaults PENDING / MEDIUM).
 * PUT: full replacement, so both become required (validation group {@link OnUpdate}).
 */
@Schema(description = "Dados de entrada de uma tarefa")
public record TaskRequest(

		@Schema(description = "Titulo unico (ignora maiusculas); espacos nas pontas sao removidos",
				example = "Estudar Spring", minLength = 3, maxLength = 100,
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "o titulo e obrigatorio")
		@Size(min = 3, max = 100, message = "o titulo deve ter entre 3 e 100 caracteres")
		String title,

		@Schema(description = "Detalhes da tarefa", example = "Unidade 2 - controladores", maxLength = 500)
		@Size(max = 500, message = "a descricao deve ter no maximo 500 caracteres")
		String description,

		@Schema(description = "Opcional no POST (padrao PENDING), obrigatorio no PUT", example = "PENDING")
		@NotNull(groups = OnUpdate.class, message = "o status e obrigatorio na atualizacao")
		TaskStatus status,

		@Schema(description = "Opcional no POST (padrao MEDIUM), obrigatorio no PUT", example = "HIGH")
		@NotNull(groups = OnUpdate.class, message = "a prioridade e obrigatoria na atualizacao")
		Priority priority,

		@Schema(description = "Data limite (AAAA-MM-DD), hoje ou futura", example = "2030-12-10")
		@FutureOrPresent(message = "a data limite nao pode estar no passado")
		LocalDate dueDate) {

	/** Validation group used only by PUT. */
	public interface OnUpdate {
	}
}
