package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudInvalidaException;
import co.com.proteccion.cis.retiros.domain.port.CalendarioNoDisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Traduce los errores a {@link ProblemDetail}. Los de Spring MVC los resuelve la clase base. */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    /** R99 solo existe en la consulta (spec, sección 4). */
    private static final String SOLICITUD_NO_EXISTE = "R99";

    @ExceptionHandler
    ProblemDetail solicitudInvalida(SolicitudInvalidaException error) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
        problema.setProperty("campo", error.campo());
        return problema;
    }

    @ExceptionHandler
    ProblemDetail idInvalido(IdInvalidoException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "id: debe ser un UUID");
    }

    @ExceptionHandler
    ProblemDetail noEncontrada(SimulacionNoEncontradaException error) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "La simulación no existe");
        problema.setProperty("codigoResultado", SOLICITUD_NO_EXISTE);
        return problema;
    }

    @ExceptionHandler
    ProblemDetail calendarioNoDisponible(CalendarioNoDisponibleException error) {
        LOG.warn(error.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, error.getMessage());
    }

    /**
     * Registra tipos y ubicación, nunca mensajes: los de PostgreSQL pueden incluir la fila con saldos y embargos.
     */
    @ExceptionHandler
    ProblemDetail errorInesperado(Exception error) {
        Throwable raiz = error;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        StackTraceElement[] pila = raiz.getStackTrace();
        LOG.error("Error inesperado tipo={} causa={} en={}", error.getClass().getName(), raiz.getClass().getName(),
                pila.length == 0 ? "desconocido" : pila[0]);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno");
    }
}
