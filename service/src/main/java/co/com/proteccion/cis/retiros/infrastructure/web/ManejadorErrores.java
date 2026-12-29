package co.com.proteccion.cis.retiros.infrastructure.web;

import java.util.List;
import java.util.UUID;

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
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import co.com.proteccion.cis.retiros.application.seguridad.AccesoDenegadoException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.DatoInvalidoException;

/** Traduce los errores a respuestas sin trazas, SQL, clases ni valores recibidos. */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);
    private static final String DATOS_INVALIDOS = "La solicitud tiene datos inválidos";

    record ErrorCampo(String campo, String mensaje) {
    }

    @ExceptionHandler
    ProblemDetail datoInvalido(DatoInvalidoException e) {
        return datosInvalidos(List.of(new ErrorCampo(e.campo(), e.getMessage())));
    }

    @ExceptionHandler
    ProblemDetail noEncontrada(SimulacionNoEncontradaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "La simulación no existe");
        problema.setProperty("codigoResultado", CodigoResultado.R99);
        return problema;
    }

    @ExceptionHandler
    ProblemDetail accesoDenegado(AccesoDenegadoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
    }

    /** El mensaje de la excepción puede contener datos de la solicitud, así que solo se registra su tipo. */
    @ExceptionHandler
    ProblemDetail inesperado(Exception e) {
        String referencia = UUID.randomUUID().toString();
        LOG.error("Error inesperado {}: {} en {}", referencia, e.getClass().getName(), origen(e));
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado");
        problema.setProperty("referencia", referencia);
        return problema;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders encabezados, HttpStatusCode estado, WebRequest peticion) {
        List<ErrorCampo> errores = e.getBindingResult().getFieldErrors().stream()
                .map(error -> new ErrorCampo(error.getField(), "es obligatorio"))
                .toList();
        return ResponseEntity.badRequest().body(datosInvalidos(errores));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders encabezados, HttpStatusCode estado, WebRequest peticion) {
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "El cuerpo debe ser un JSON válido, con fechas AAAA-MM-DD e importes numéricos sin comillas"));
    }

    private static ProblemDetail datosInvalidos(List<ErrorCampo> errores) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, DATOS_INVALIDOS);
        problema.setProperty("errores", errores);
        return problema;
    }

    private static Object origen(Exception e) {
        String base = "co.com.proteccion.cis.retiros";
        for (StackTraceElement elemento : e.getStackTrace()) {
            if (elemento.getClassName().startsWith(base)) {
                return elemento;
            }
        }
        return "origen externo";
    }
}
