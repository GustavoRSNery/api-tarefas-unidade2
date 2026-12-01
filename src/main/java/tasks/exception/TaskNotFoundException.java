package tasks.exception;

public class TaskNotFoundException extends RuntimeException {

	public TaskNotFoundException(Long id) {
		super("Tarefa com id " + id + " nao encontrada");
	}
}
