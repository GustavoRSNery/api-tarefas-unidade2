package tasks.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

/** Single error format returned by every endpoint. {@code fields} only appears on validation errors. */
@Schema(description = "Formato unico de erro")
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
		OffsetDateTime timestamp,
		@Schema(example = "404") int status,
		@Schema(example = "Not Found") String error,
		@Schema(example = "Tarefa com id 9 nao encontrada") String message,
		@Schema(example = "/api/tarefas/9") String path,
		List<FieldError> fields) {

	public record FieldError(
			@Schema(example = "title") String field,
			@Schema(example = "o titulo deve ter entre 3 e 100 caracteres") String reason) {
	}
}
