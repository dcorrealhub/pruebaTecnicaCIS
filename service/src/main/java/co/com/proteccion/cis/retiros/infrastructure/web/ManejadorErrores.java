package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontrada;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponible;
import com.fasterxml.jackson.databind.JsonMappingException;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.NestedExceptionUtils;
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

/**
 * Errores en application/problem+json (sección 5.3). Los textos son propios: los de Spring y Jackson
 * citan el valor recibido o nombres internos.
 */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);
    private static final String PAQUETE_BASE = "co.com.proteccion.cis.retiros";

    @ExceptionHandler
    ProblemDetail noEncontrada(SimulacionNoEncontrada e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "La simulación no existe");
        problema.setProperty("codigoResultado", "R99");
        return problema;
    }

    @ExceptionHandler
    ProblemDetail sinCalendario(CalendarioNoDisponible e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY,
                "No hay calendario de festivos para el año " + e.anio());
    }

    @ExceptionHandler
    ResponseEntity<Object> falloInterno(Exception e, WebRequest request) {
        return handleExceptionInternal(e, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object cuerpo, HttpHeaders cabeceras,
                                                             HttpStatusCode estado, WebRequest request) {
        if (estado.is5xxServerError()) {
            registrar(e);
        }
        return super.handleExceptionInternal(e, ProblemDetail.forStatusAndDetail(estado, detalle(e, estado)),
                cabeceras, estado, request);
    }

    /** Sin el mensaje de la excepción: el de la base de datos puede traer la fila con sus montos. */
    private static void registrar(Exception e) {
        String lugar = Arrays.stream(e.getStackTrace())
                .filter(paso -> paso.getClassName().startsWith(PAQUETE_BASE))
                .map(StackTraceElement::toString)
                .collect(Collectors.joining(" < "));
        LOG.error("Fallo interno {} causado por {} en {}", e.getClass().getName(),
                NestedExceptionUtils.getMostSpecificCause(e).getClass().getName(), lugar);
    }

    private static String detalle(Exception e, HttpStatusCode estado) {
        if (e instanceof MethodArgumentNotValidException noValido) {
            return noValido.getBindingResult().getAllErrors().stream()
                    .map(DefaultMessageSourceResolvable::getDefaultMessage)
                    .sorted()
                    .collect(Collectors.joining("; "));
        }
        if (e instanceof HandlerMethodValidationException) {
            return "El identificador debe ser un UUID de 36 caracteres";
        }
        if (e instanceof HttpMessageNotReadableException) {
            return campoIlegible(e.getCause());
        }
        return switch (estado.value()) {
            case 404 -> "La ruta no existe";
            case 405 -> "Método no admitido";
            case 406 -> "Solo se responde application/json";
            case 415 -> "El cuerpo debe ser application/json";
            case 500 -> "No se pudo procesar la solicitud";
            default -> "La solicitud no es válida";
        };
    }

    private static String campoIlegible(Throwable causa) {
        if (causa instanceof JsonMappingException json && !json.getPath().isEmpty()
                && json.getPath().get(0).getFieldName() != null) {
            return json.getPath().get(0).getFieldName() + " no tiene el tipo o el formato esperado";
        }
        return "El cuerpo no es un objeto JSON válido de máximo 16 KB";
    }
}
