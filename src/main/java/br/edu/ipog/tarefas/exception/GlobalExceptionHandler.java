package br.edu.ipog.tarefas.exception;

import br.edu.ipog.tarefas.dto.ErroResponse;
import br.edu.ipog.tarefas.dto.ErroResponse.CampoInvalido;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Traduz toda excecao em uma resposta JSON padronizada ({@link ErroResponse}).
 * O cliente sempre recebe status coerente e mensagem util; detalhes internos ficam so no log.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(TarefaNaoEncontradaException.class)
	ResponseEntity<ErroResponse> naoEncontrada(TarefaNaoEncontradaException ex, HttpServletRequest req) {
		return erro(HttpStatus.NOT_FOUND, ex.getMessage(), req, List.of());
	}

	@ExceptionHandler(TituloDuplicadoException.class)
	ResponseEntity<ErroResponse> duplicado(TituloDuplicadoException ex, HttpServletRequest req) {
		return erro(HttpStatus.CONFLICT, ex.getMessage(), req, List.of());
	}

	/** Falha de Bean Validation no corpo (@Valid / @Validated). */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ErroResponse> corpoInvalido(MethodArgumentNotValidException ex, HttpServletRequest req) {
		List<CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
				.map(GlobalExceptionHandler::campo)
				.sorted(Comparator.comparing(CampoInvalido::campo))
				.toList();
		return erro(HttpStatus.BAD_REQUEST, "Dados da tarefa invalidos", req, campos);
	}

	/** Falha de validacao de metodo (Spring 6.1+), por seguranca tratada no mesmo formato. */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ResponseEntity<ErroResponse> metodoInvalido(HandlerMethodValidationException ex, HttpServletRequest req) {
		List<CampoInvalido> campos = ex.getParameterValidationResults().stream()
				.flatMap(r -> r.getResolvableErrors().stream()
						.map(e -> e instanceof FieldError fe ? campo(fe)
								: new CampoInvalido(r.getMethodParameter().getParameterName(), e.getDefaultMessage())))
				.toList();
		return erro(HttpStatus.BAD_REQUEST, "Parametros invalidos", req, campos);
	}

	/** JSON malformado, tipo errado, enum inexistente ou campo desconhecido. */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ErroResponse> jsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest req) {
		Throwable causa = ex.getMostSpecificCause();
		String mensagem = "Corpo da requisicao ausente ou JSON malformado";
		if (causa instanceof UnrecognizedPropertyException up) {
			mensagem = "Campo nao permitido: '" + up.getPropertyName() + "'";
		} else if (causa instanceof InvalidFormatException inv) {
			String campo = inv.getPath().isEmpty() ? "?" : inv.getPath().getLast().getPropertyName();
			Class<?> tipo = inv.getTargetType();
			mensagem = "Valor invalido para o campo '" + campo + "'";
			if (tipo != null && tipo.isEnum()) {
				mensagem += ". Valores aceitos: " + Arrays.toString(tipo.getEnumConstants());
			} else if (tipo != null && tipo.getSimpleName().equals("LocalDate")) {
				mensagem += ". Formato esperado: AAAA-MM-DD";
			}
		}
		return erro(HttpStatus.BAD_REQUEST, mensagem, req, List.of());
	}

	/** Path/query param com tipo errado: /api/tarefas/abc ou ?status=XYZ. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<ErroResponse> tipoInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
		String mensagem = "Valor '" + ex.getValue() + "' invalido para o parametro '" + ex.getName() + "'";
		Class<?> tipo = ex.getRequiredType();
		if (tipo != null && tipo.isEnum()) {
			mensagem += ". Valores aceitos: " + Arrays.toString(tipo.getEnumConstants());
		}
		return erro(HttpStatus.BAD_REQUEST, mensagem, req, List.of());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ErroResponse> metodoNaoSuportado(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
		String mensagem = "Metodo " + ex.getMethod() + " nao suportado neste endpoint";
		if (ex.getSupportedHttpMethods() != null) {
			mensagem += ". Metodos aceitos: " + ex.getSupportedHttpMethods();
		}
		return erro(HttpStatus.METHOD_NOT_ALLOWED, mensagem, req, List.of());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ErroResponse> midiaNaoSuportada(HttpMediaTypeNotSupportedException ex, HttpServletRequest req) {
		return erro(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				"Content-Type nao suportado. Use application/json", req, List.of());
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	ResponseEntity<ErroResponse> naoAceitavel(HttpMediaTypeNotAcceptableException ex, HttpServletRequest req) {
		return erro(HttpStatus.NOT_ACCEPTABLE, "Esta API responde apenas application/json", req, List.of());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ErroResponse> rotaInexistente(NoResourceFoundException ex, HttpServletRequest req) {
		return erro(HttpStatus.NOT_FOUND, "Endpoint nao encontrado", req, List.of());
	}

	/** Qualquer erro nao previsto: 500 generico, sem vazar detalhes; a causa vai para o log. */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ErroResponse> inesperado(Exception ex, HttpServletRequest req) {
		log.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), ex);
		return erro(HttpStatus.INTERNAL_SERVER_ERROR,
				"Erro interno no servidor. Tente novamente mais tarde.", req, List.of());
	}

	private static CampoInvalido campo(FieldError fe) {
		return new CampoInvalido(fe.getField(), fe.getDefaultMessage());
	}

	private static ResponseEntity<ErroResponse> erro(HttpStatus status, String mensagem,
			HttpServletRequest req, List<CampoInvalido> campos) {
		ErroResponse corpo = new ErroResponse(OffsetDateTime.now(), status.value(),
				status.getReasonPhrase(), mensagem, req.getRequestURI(), campos);
		return ResponseEntity.status(status).body(corpo);
	}
}
