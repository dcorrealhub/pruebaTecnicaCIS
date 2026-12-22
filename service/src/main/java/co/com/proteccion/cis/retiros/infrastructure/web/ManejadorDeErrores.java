package co.com.proteccion.cis.retiros.infrastructure.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import co.com.proteccion.cis.retiros.domain.model.CalendarioSinCoberturaException;
import co.com.proteccion.cis.retiros.domain.model.EntradaInvalidaException;

/** Traduce los errores a respuestas genéricas. */
@RestControllerAdvice
public class ManejadorDeErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorDeErrores.class);
    private static final String SOLICITUD_NO_VALIDA = "La solicitud no es válida";

    /** Cubre los errores propios de Spring MVC: validación, JSON mal formado, tipo de contenido, método. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception error, Object cuerpo, HttpHeaders cabeceras,
            HttpStatusCode estado, WebRequest peticion) {
        if (estado.is5xxServerError()) {
            registrarTipo(error);
        }
        String mensaje = estado.is4xxClientError() ? SOLICITUD_NO_VALIDA : "No fue posible procesar la solicitud";
        return new ResponseEntity<>(ErrorResponse.de(mensaje), cabeceras, estado);
    }

    @ExceptionHandler(EntradaInvalidaException.class)
    ResponseEntity<ErrorResponse> entradaInvalida() {
        return ResponseEntity.badRequest().body(ErrorResponse.de(SOLICITUD_NO_VALIDA));
    }

    @ExceptionHandler(SimulacionNoEncontradaException.class)
    ResponseEntity<ErrorResponse> noEncontrada() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("R99", "La simulación no existe"));
    }

    /** El mensaje de la excepción lleva el año recibido, por eso no se devuelve. */
    @ExceptionHandler(CalendarioSinCoberturaException.class)
    ResponseEntity<ErrorResponse> sinCalendario() {
        LOG.warn("Simulación rechazada: no hay calendario de festivos para la fecha pedida");
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ErrorResponse.de("No es posible calcular la fecha de valoración"));
    }

    /**
     * Solo se registra el tipo: los mensajes de la base de datos pueden incluir los valores de la fila.
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> inesperado(Exception error) {
        registrarTipo(error);
        return ResponseEntity.internalServerError().body(ErrorResponse.de("No fue posible procesar la solicitud"));
    }

    private static void registrarTipo(Exception error) {
        LOG.error("Error no controlado de tipo {}", error.getClass().getName());
    }
}
