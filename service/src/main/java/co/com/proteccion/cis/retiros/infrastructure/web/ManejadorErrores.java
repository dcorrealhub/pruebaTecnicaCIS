package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.SimulacionNoExisteException;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import com.fasterxml.jackson.databind.JsonMappingException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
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
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Traduce los errores a respuestas {@code application/problem+json} sin trazas, SQL ni valores recibidos. */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    /** Campo inválido y qué se espera de él. */
    public record ErrorCampo(String campo, String mensaje) {
    }

    /** R99: la simulación no existe. */
    @ExceptionHandler
    ProblemDetail noExiste(SimulacionNoExisteException e) {
        var problema = problema(HttpStatus.NOT_FOUND, "Simulación no encontrada", e.getMessage());
        problema.setProperty("codigo", "R99");
        return problema;
    }

    /** RN-11: no se puede valorar sin los festivos del año. */
    @ExceptionHandler
    ProblemDetail sinCalendario(CalendarioNoDisponibleException e) {
        LOG.warn("Falta el calendario de festivos del año {}", e.anio());
        return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Calendario no disponible", e.getMessage());
    }

    /** El mensaje de la excepción puede traer SQL o importes: al log solo va el tipo y el punto del fallo. */
    @ExceptionHandler
    ProblemDetail inesperado(Exception e) {
        StackTraceElement[] traza = e.getStackTrace();
        LOG.error("Error inesperado: {} en {}", e.getClass().getName(), traza.length == 0 ? "?" : traza[0]);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", "No se pudo procesar la solicitud.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        return entradaInvalida(e, e.getFieldErrors().stream()
                .map(error -> new ErrorCampo(error.getField(), error.getDefaultMessage())).toList(),
                cabeceras, peticion);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        List<ErrorCampo> errores = e.getCause() instanceof JsonMappingException causa
                ? causa.getPath().stream().map(JsonMappingException.Reference::getFieldName)
                        .filter(campo -> campo != null)
                        .map(campo -> new ErrorCampo(campo, "tiene un formato no válido")).toList()
                : List.of();
        return entradaInvalida(e, errores, cabeceras, peticion);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders cabeceras,
            HttpStatusCode estado, WebRequest peticion) {
        String campo = e instanceof MethodArgumentTypeMismatchException argumento ? argumento.getName()
                : e.getPropertyName();
        return entradaInvalida(e, List.of(new ErrorCampo(campo, "tiene un formato no válido")), cabeceras, peticion);
    }

    private ResponseEntity<Object> entradaInvalida(Exception e, List<ErrorCampo> errores, HttpHeaders cabeceras,
            WebRequest peticion) {
        var problema = problema(HttpStatus.BAD_REQUEST, "Solicitud no válida", errores.isEmpty()
                ? "El cuerpo de la solicitud no se puede leer." : "Revise los campos indicados.");
        problema.setProperty("errores", errores);
        return handleExceptionInternal(e, problema, cabeceras, HttpStatus.BAD_REQUEST, peticion);
    }

    private static ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        var problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
