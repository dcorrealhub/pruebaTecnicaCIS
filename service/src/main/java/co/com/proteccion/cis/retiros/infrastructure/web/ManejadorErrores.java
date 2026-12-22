package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontradaException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.UUID;

/**
 * Traduce excepciones a respuestas genéricas.
 *
 * <p>De un error del cliente se registra el tipo y los campos, nunca los valores recibidos.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);
    private static final String SOLICITUD_INVALIDA = "SOLICITUD_INVALIDA";
    private static final String ERROR_INTERNO = "ERROR_INTERNO";

    @ExceptionHandler(SimulacionNoEncontradaException.class)
    ResponseEntity<ErrorResponse> noEncontrada(SimulacionNoEncontradaException e) {
        var error = new ErrorResponse(
                CodigoResultado.R99.name(), e.getMessage(), List.of(), UUID.randomUUID());
        LOG.info("Simulación no encontrada correlacion={}", error.correlacion());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> inesperado(Exception e) {
        return ResponseEntity.internalServerError().body(errorInterno(e));
    }

    private static ErrorResponse errorInterno(Exception e) {
        var error = new ErrorResponse(
                ERROR_INTERNO, "No fue posible procesar la solicitud", List.of(), UUID.randomUUID());
        LOG.error("Error inesperado correlacion={}", error.correlacion(), e);
        return error;
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object cuerpo, HttpHeaders encabezados, HttpStatusCode estado, WebRequest request) {
        if (estado.is5xxServerError()) {
            return ResponseEntity.status(estado).headers(encabezados).body(errorInterno(e));
        }
        var error = new ErrorResponse(
                SOLICITUD_INVALIDA, "La solicitud no es válida", camposInvalidos(e), UUID.randomUUID());
        LOG.warn("Solicitud rechazada estado={} tipo={} campos={} correlacion={}",
                estado.value(), e.getClass().getSimpleName(), error.campos(), error.correlacion());
        return ResponseEntity.status(estado).headers(encabezados).body(error);
    }

    private static List<String> camposInvalidos(Exception e) {
        if (!(e instanceof MethodArgumentNotValidException invalida)) {
            return List.of();
        }
        return invalida.getFieldErrors().stream().map(FieldError::getField).distinct().sorted().toList();
    }
}
