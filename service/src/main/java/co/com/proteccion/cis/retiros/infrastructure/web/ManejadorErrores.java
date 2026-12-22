package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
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
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.UUID;

/** Único punto que traduce errores a HTTP. Las respuestas no incluyen detalles internos ni valores del cuerpo. */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(SimulacionNoEncontradaException.class)
    ProblemDetail noEncontrada() {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, CodigoResultado.R99.descripcion());
        problema.setProperty("codigoResultado", CodigoResultado.R99.name());
        return problema;
    }

    /** El mensaje de la excepción puede traer datos de la petición: solo se registra su tipo y su origen. */
    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception error) {
        UUID referencia = UUID.randomUUID();
        StackTraceElement[] traza = error.getStackTrace();
        LOG.error("Error inesperado. referencia={} tipo={} origen={}", referencia, error.getClass().getName(),
                traza.length > 0 ? traza[0] : "desconocido");
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno");
        problema.setProperty("referencia", referencia);
        return problema;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ErrorCampo> errores = error.getBindingResult().getFieldErrors().stream()
                .map(campo -> new ErrorCampo(campo.getField(), campo.getDefaultMessage())).toList();
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, "Hay campos no válidos");
        problema.setProperty("errores", errores);
        return handleExceptionInternal(error, problema, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, "El cuerpo de la petición no es válido");
        return handleExceptionInternal(error, problema, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, "Un parámetro no tiene el formato esperado");
        return handleExceptionInternal(error, problema, headers, status, request);
    }

    record ErrorCampo(String campo, String mensaje) {
    }
}
