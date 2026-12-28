package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import java.net.URI;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Errores como ProblemDetail, sin valores recibidos ni detalles internos. */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    public record ErrorCampo(String campo, String mensaje) {
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, "La solicitud tiene campos inválidos.");
        problema.setProperty("errores", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ErrorCampo(error.getField(), error.getDefaultMessage()))
                .toList());
        return super.handleExceptionInternal(ex, problema, headers, status, request);
    }

    /** El único parámetro tipado es el id: si no es un UUID, el recurso no existe. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(ex, null, headers, HttpStatus.NOT_FOUND, request);
    }

    /**
     * Por aquí pasan los errores que detecta Spring: su cuerpo puede repetir lo recibido y se
     * reemplaza. Los propios llaman a {@code super} para conservarlo.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status,
                status.value() == 404 ? "Recurso no encontrado." : "No se pudo procesar la solicitud.");
        return super.handleExceptionInternal(ex, problema, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        if (body instanceof ProblemDetail problema) {
            // Si queda nulo, Spring pone la ruta pedida (con el valor recibido).
            problema.setInstance(URI.create("about:blank"));
        }
        return super.createResponseEntity(body, headers, status, request);
    }

    @ExceptionHandler(CalendarioNoDisponibleException.class)
    ResponseEntity<Object> sinCalendario(CalendarioNoDisponibleException ex, WebRequest request) {
        return super.handleExceptionInternal(ex, ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY,
                        "No hay calendario de festivos para calcular la fecha de valoración de esta solicitud."),
                new HttpHeaders(), HttpStatus.UNPROCESSABLE_ENTITY, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> inesperado(Exception ex, WebRequest request) {
        String correlacion = UUID.randomUUID().toString();
        // Solo clases y marcos de pila: los mensajes (p. ej. de JDBC) pueden contener datos.
        Throwable raiz = NestedExceptionUtils.getMostSpecificCause(ex);
        LOG.error("Error no controlado correlacion={} clase={} causaRaiz={}{}", correlacion, ex.getClass().getName(),
                raiz.getClass().getName(), Arrays.stream(raiz.getStackTrace())
                        .map(marco -> "\n\tat " + marco)
                        .collect(Collectors.joining()));
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno. Reporte el identificador de correlación.");
        problema.setProperty("correlacion", correlacion);
        return super.handleExceptionInternal(ex, problema, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }
}
