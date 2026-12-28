package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontradaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> manejarValidacion(MethodArgumentNotValidException excepcion) {
        List<String> detalles = excepcion.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .distinct()
                .toList();
        return ResponseEntity.badRequest().body(new ErrorApi(
                "ENTRADA_INVALIDA",
                "La estructura de la solicitud no cumple el contrato.",
                detalles));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorApi> manejarEstructuraInvalida(Exception excepcion) {
        return ResponseEntity.badRequest().body(new ErrorApi(
                "ENTRADA_INVALIDA",
                "El cuerpo o los parámetros no tienen un formato válido.",
                List.of()));
    }

    @ExceptionHandler(SimulacionNoEncontradaException.class)
    public ResponseEntity<ErrorApi> manejarNoEncontrada(SimulacionNoEncontradaException excepcion) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorApi(
                "SIMULACION_NO_ENCONTRADA",
                "No existe una simulación con el identificador indicado.",
                List.of()));
    }

    @ExceptionHandler(ResultadoMontoNoPositivoPendienteException.class)
    public ResponseEntity<ErrorApi> manejarMontoNoPositivoPendiente(
            ResultadoMontoNoPositivoPendienteException excepcion) {
        return ResponseEntity.unprocessableEntity().body(new ErrorApi(
                "RESULTADO_CONTRATO_PENDIENTE",
                "Decisión técnica provisional: no se expone ni persiste una aprobación con monto no positivo; "
                        + "requiere definición de negocio.",
                List.of()));
    }
}
