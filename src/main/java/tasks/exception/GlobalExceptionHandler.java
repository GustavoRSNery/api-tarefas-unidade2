package tasks.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tasks.dto.ErrorResponse;
import tasks.dto.ErrorResponse.FieldError;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Turns every exception into the single {@link ErrorResponse} format.
 * The client always gets a consistent status and a useful message; internals only go to the log.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(TaskNotFoundException.class)
	ResponseEntity<ErrorResponse> notFound(TaskNotFoundException ex, HttpServletRequest req) {
		return error(HttpStatus.NOT_FOUND, ex.getMessage(), req);
	}

	@ExceptionHandler(DuplicateTitleException.class)
	ResponseEntity<ErrorResponse> duplicate(DuplicateTitleException ex, HttpServletRequest req) {
		return error(HttpStatus.CONFLICT, ex.getMessage(), req);
	}

	/** Bean Validation failure on the body (@Valid / @Validated). */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ErrorResponse> invalidBody(MethodArgumentNotValidException ex, HttpServletRequest req) {
		List<FieldError> fields = ex.getBindingResult().getFieldErrors().stream()
				.map(GlobalExceptionHandler::field)
				.sorted(Comparator.comparing(FieldError::field))
				.toList();
		return error(HttpStatus.BAD_REQUEST, "Dados da tarefa invalidos", req, fields);
	}

	/** Method validation failure (Spring 6.1+), same format. */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ResponseEntity<ErrorResponse> invalidMethod(HandlerMethodValidationException ex, HttpServletRequest req) {
		List<FieldError> fields = ex.getParameterValidationResults().stream()
				.flatMap(r -> r.getResolvableErrors().stream()
						.map(e -> e instanceof org.springframework.validation.FieldError fe ? field(fe)
								: new FieldError(r.getMethodParameter().getParameterName(), e.getDefaultMessage())))
				.toList();
		return error(HttpStatus.BAD_REQUEST, "Parametros invalidos", req, fields);
	}

	/** Malformed JSON, wrong type, unknown enum value or unknown field. */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
		String message = "Corpo da requisicao ausente ou JSON malformado";
		// Walk the cause chain: the root cause may be e.g. a DateTimeParseException wrapped by Jackson.
		for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
			if (cause instanceof UnrecognizedPropertyException up) {
				message = "Campo nao permitido: '" + up.getPropertyName() + "'";
				break;
			}
			if (cause instanceof MismatchedInputException mi && mi.getTargetType() != null && !mi.getPath().isEmpty()) {
				String name = mi.getPath().getLast().getPropertyName();
				message = "Valor invalido para o campo '" + name + "'" + hint(mi.getTargetType());
				break;
			}
		}
		return error(HttpStatus.BAD_REQUEST, message, req);
	}

	/** Path/query param of the wrong type: /api/tarefas/abc or ?status=XYZ. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<ErrorResponse> typeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
		String message = "Valor '" + ex.getValue() + "' invalido para o parametro '" + ex.getName() + "'"
				+ hint(ex.getRequiredType());
		return error(HttpStatus.BAD_REQUEST, message, req);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ErrorResponse> methodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
		String message = "Metodo " + ex.getMethod() + " nao suportado neste endpoint";
		if (ex.getSupportedHttpMethods() != null) {
			message += ". Metodos aceitos: " + ex.getSupportedHttpMethods();
		}
		return error(HttpStatus.METHOD_NOT_ALLOWED, message, req);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ErrorResponse> unsupportedMedia(HttpMediaTypeNotSupportedException ex, HttpServletRequest req) {
		return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type nao suportado. Use application/json", req);
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	ResponseEntity<ErrorResponse> notAcceptable(HttpMediaTypeNotAcceptableException ex, HttpServletRequest req) {
		return error(HttpStatus.NOT_ACCEPTABLE, "Esta API responde apenas application/json", req);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ErrorResponse> noRoute(NoResourceFoundException ex, HttpServletRequest req) {
		return error(HttpStatus.NOT_FOUND, "Endpoint nao encontrado", req);
	}

	/** Anything unexpected: generic 500 without leaking details; the cause goes to the log. */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ErrorResponse> unexpected(Exception ex, HttpServletRequest req) {
		log.error("Unexpected error on {} {}", req.getMethod(), req.getRequestURI(), ex);
		return error(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor. Tente novamente mais tarde.", req);
	}

	private static String hint(Class<?> type) {
		if (type != null && type.isEnum()) {
			return ". Valores aceitos: " + Arrays.toString(type.getEnumConstants());
		}
		if (LocalDate.class.equals(type)) {
			return ". Formato esperado: AAAA-MM-DD";
		}
		return "";
	}

	private static FieldError field(org.springframework.validation.FieldError fe) {
		return new FieldError(fe.getField(), fe.getDefaultMessage());
	}

	private static ResponseEntity<ErrorResponse> error(HttpStatus status, String message, HttpServletRequest req) {
		return error(status, message, req, List.of());
	}

	private static ResponseEntity<ErrorResponse> error(HttpStatus status, String message,
			HttpServletRequest req, List<FieldError> fields) {
		ErrorResponse body = new ErrorResponse(OffsetDateTime.now(), status.value(),
				status.getReasonPhrase(), message, req.getRequestURI(), fields);
		return ResponseEntity.status(status).body(body);
	}
}
