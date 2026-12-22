package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontradaException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.UUID;

/**
 * Mensajes genéricos para el cliente; el detalle técnico va al log con un id de correlación
 * (ver CLAUDE.md del usuario, "Seguridad — mentalidad permanente").
 */
@RestControllerAdvice
public class ManejadorErroresGlobal {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErroresGlobal.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail manejarValidacion(MethodArgumentNotValidException ex) {
        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problema.setTitle("Solicitud inválida");
        problema.setDetail("Uno o más campos no cumplen el formato esperado.");
        problema.setProperty("errores", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList());
        return problema;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail manejarIdInvalido(MethodArgumentTypeMismatchException ex) {
        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problema.setTitle("Identificador inválido");
        problema.setDetail("El identificador de la simulación no tiene un formato válido.");
        return problema;
    }

    @ExceptionHandler(SimulacionNoEncontradaException.class)
    public ProblemDetail manejarNoEncontrada(SimulacionNoEncontradaException ex) {
        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problema.setTitle("Simulación no encontrada");
        problema.setDetail("No existe una simulación con el id solicitado.");
        return problema;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail manejarErrorInesperado(Exception ex, HttpServletRequest request) {
        String idCorrelacion = UUID.randomUUID().toString();
        log.error("Error no controlado [{}] en {}: {}", idCorrelacion, request.getRequestURI(), ex.getMessage(), ex);

        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problema.setTitle("Error interno");
        problema.setDetail("Ocurrió un error inesperado. Referencia: " + idCorrelacion);
        return problema;
    }
}
