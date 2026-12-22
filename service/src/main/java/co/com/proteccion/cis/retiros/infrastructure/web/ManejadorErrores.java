package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontradaException;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.model.SolicitudInvalidaException;
import com.fasterxml.jackson.databind.JsonMappingException;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Traduce errores a {@code application/problem+json}, sin valores recibidos ni detalles internos. */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    record ErrorCampo(String campo, String mensaje) {
    }

    @ExceptionHandler
    ProblemDetail noEncontrada(SimulacionNoEncontradaException error) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
        problema.setProperty("codigoResultado", error.codigo().name());
        return problema;
    }

    @ExceptionHandler
    ProblemDetail sinCalendario(CalendarioNoDisponibleException error) {
        LOG.warn("Falta el calendario de festivos del año {}", error.anio());
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail solicitudInvalida(SolicitudInvalidaException error) {
        return peticionInvalida(List.of(new ErrorCampo(error.campo(), "no es válido")));
    }

    /** El mensaje de la excepción puede traer datos del afiliado, por ejemplo la fila rechazada por la base. */
    @ExceptionHandler
    ProblemDetail inesperado(Exception error) {
        StackTraceElement[] traza = error.getStackTrace();
        LOG.error("Error no controlado: {} en {}", causas(error), traza.length > 0 ? traza[0] : "?");
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "No fue posible procesar la petición");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException error,
            HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        List<ErrorCampo> errores = error.getBindingResult().getFieldErrors().stream()
                .map(campo -> new ErrorCampo(campo.getField(), campo.getDefaultMessage()))
                .toList();
        return handleExceptionInternal(error, peticionInvalida(errores), cabeceras, estado, peticion);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException error,
            HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        List<ErrorCampo> errores = error.getAllValidationResults().stream()
                .flatMap(parametro -> parametro.getResolvableErrors().stream()
                        .map(fallo -> new ErrorCampo(parametro.getMethodParameter().getParameterName(),
                                fallo.getDefaultMessage())))
                .toList();
        return handleExceptionInternal(error, peticionInvalida(errores), cabeceras, estado, peticion);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException error,
            HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        String campo = error.getCause() instanceof JsonMappingException causa
                ? causa.getPath().stream().map(JsonMappingException.Reference::getFieldName).filter(Objects::nonNull)
                        .collect(Collectors.joining("."))
                : "";
        List<ErrorCampo> errores = campo.isEmpty()
                ? List.of()
                : List.of(new ErrorCampo(campo, "tiene un tipo o formato no válido"));
        return handleExceptionInternal(error, peticionInvalida(errores), cabeceras, estado, peticion);
    }

    /** Clases de la cadena de causas y su SQLState, sin mensajes. */
    private static String causas(Throwable error) {
        return Stream.iterate(error, Objects::nonNull, Throwable::getCause)
                .limit(10)
                .map(e -> e.getClass().getName() + (e instanceof SQLException sql ? " " + sql.getSQLState() : ""))
                .collect(Collectors.joining(" <- "));
    }

    private static ProblemDetail peticionInvalida(List<ErrorCampo> errores) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "La petición no es válida");
        problema.setProperty("errores", errores);
        return problema;
    }
}
