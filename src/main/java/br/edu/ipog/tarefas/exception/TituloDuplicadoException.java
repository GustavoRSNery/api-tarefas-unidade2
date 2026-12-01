package br.edu.ipog.tarefas.exception;

public class TituloDuplicadoException extends RuntimeException {

	public TituloDuplicadoException(String titulo) {
		super("Ja existe uma tarefa com o titulo '" + titulo + "'");
	}
}
