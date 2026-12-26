package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.FechaValoracionFueraDeRangoException;
import co.com.proteccion.cis.retiros.domain.model.SaldoNetoFueraDeRangoException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce excepciones a respuestas de error. La clase base conserva los códigos que Spring ya
 * clasifica (404, 405, 406, 415...); aquí solo se cambia el cuerpo.
 *
 * <p>Ningún mensaje de excepción llega a la respuesta ni a los logs: puede contener SQL o datos
 * de la solicitud.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);
    private static final String PAQUETE_PROPIO = "co.com.proteccion.";

    @ExceptionHandler
    ResponseEntity<Object> peticionInvalida(PeticionInvalidaException error) {
        return peticionInvalida(error.errores());
    }

    /** C-3. */
    @ExceptionHandler
    ResponseEntity<Object> netoFueraDeRango(SaldoNetoFueraDeRangoException error) {
        String mensaje = "El saldo menos los embargos debe tener máximo 13 dígitos enteros.";
        return peticionInvalida(List.of(
                new ErrorCampo("saldoDisponible", mensaje), new ErrorCampo("valorEmbargos", mensaje)));
    }

    /** C-8. */
    @ExceptionHandler
    ResponseEntity<Object> fechaFueraDeRango(FechaValoracionFueraDeRangoException error) {
        return peticionInvalida(List.of(new ErrorCampo(
                "fechaRadicacion", "La fecha de valoración resultante no puede ser posterior al 9999-12-31.")));
    }

    /** C-15: lo que nadie clasificó antes. */
    @ExceptionHandler
    ResponseEntity<Object> inesperado(Exception error) {
        LOG.error("Error inesperado: {}", describirSinMensajes(error));
        return responder(new HttpHeaders(), ErrorRespuesta.general(500, "Error interno",
                "Ocurrió un error inesperado. La petición no se pudo completar."));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException error, HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        return peticionInvalida(List.of());
    }

    /** Punto común de los errores que Spring clasifica (C-16). Conserva estado y cabeceras, como Allow. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception error, Object cuerpo, HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        if (estado.is5xxServerError()) {
            return inesperado(error);
        }
        String titulo = switch (estado.value()) {
            case 404 -> "Recurso no encontrado";
            case 405 -> "Método no permitido";
            case 406 -> "Formato de respuesta no admitido";
            case 415 -> "Tipo de contenido no admitido";
            default -> "Petición no admitida";
        };
        return responder(cabeceras, ErrorRespuesta.general(
                estado.value(), titulo, "La petición no corresponde a una operación de esta API."));
    }

    private static ResponseEntity<Object> peticionInvalida(List<ErrorCampo> errores) {
        return responder(new HttpHeaders(), ErrorRespuesta.peticionInvalida(errores));
    }

    private static ResponseEntity<Object> responder(HttpHeaders cabeceras, ErrorRespuesta cuerpo) {
        return ResponseEntity.status(cuerpo.status())
                .headers(cabeceras)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(cuerpo);
    }

    /** Tipo de cada excepción de la cadena y las líneas propias donde ocurrió. */
    private static String describirSinMensajes(Throwable error) {
        return Stream.iterate(error, Objects::nonNull, Throwable::getCause)
                .limit(10)
                .map(causa -> causa.getClass().getName() + lineasPropias(causa))
                .collect(Collectors.joining(" <- "));
    }

    private static String lineasPropias(Throwable error) {
        return Arrays.stream(error.getStackTrace())
                .filter(linea -> linea.getClassName().startsWith(PAQUETE_PROPIO))
                .limit(5)
                .map(StackTraceElement::toString)
                .collect(Collectors.joining(", ", " [", "]"));
    }
}
