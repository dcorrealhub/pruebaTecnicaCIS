package co.com.proteccion.cis.retiros.infrastructure.web;

/**
 * Respuesta API provisional para resultados de aprobación sin monto positivo.
 */
public class ResultadoMontoNoPositivoPendienteException extends RuntimeException {
    public ResultadoMontoNoPositivoPendienteException() {
        super("Aprobación con monto no positivo pendiente de definición contractual.");
    }
}
