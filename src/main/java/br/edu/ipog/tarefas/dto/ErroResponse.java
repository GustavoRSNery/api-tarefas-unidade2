package br.edu.ipog.tarefas.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Formato unico de erro devolvido por todos os endpoints.
 *
 * @param campos presente apenas em erros de validacao (lista de campo + motivo)
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErroResponse(
		OffsetDateTime timestamp,
		int status,
		String erro,
		String mensagem,
		String caminho,
		List<CampoInvalido> campos) {

	public record CampoInvalido(String campo, String motivo) {
	}
}
