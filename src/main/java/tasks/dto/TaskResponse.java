package tasks.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tasks.model.Priority;
import tasks.model.Task;
import tasks.model.TaskStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Task as returned to the client (the entity never leaves the service). */
@Schema(description = "Tarefa devolvida pela API")
public record TaskResponse(
		@Schema(example = "1") Long id,
		@Schema(example = "Estudar Spring") String title,
		@Schema(example = "Unidade 2 - controladores") String description,
		@Schema(example = "PENDING") TaskStatus status,
		@Schema(example = "HIGH") Priority priority,
		@Schema(example = "2030-12-10") LocalDate dueDate,
		@Schema(description = "true se passou da data limite e nao esta DONE", example = "false") boolean overdue,
		@Schema(example = "2026-11-30T22:10:00-03:00") OffsetDateTime createdAt,
		@Schema(example = "2026-11-30T22:10:00-03:00") OffsetDateTime updatedAt) {

	public static TaskResponse from(Task t) {
		boolean overdue = t.getDueDate() != null
				&& t.getStatus() != TaskStatus.DONE
				&& t.getDueDate().isBefore(LocalDate.now());
		return new TaskResponse(t.getId(), t.getTitle(), t.getDescription(), t.getStatus(),
				t.getPriority(), t.getDueDate(), overdue, t.getCreatedAt(), t.getUpdatedAt());
	}
}
