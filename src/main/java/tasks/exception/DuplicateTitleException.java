package tasks.exception;

public class DuplicateTitleException extends RuntimeException {

	public DuplicateTitleException(String title) {
		super("Ja existe uma tarefa com o titulo '" + title + "'");
	}
}
