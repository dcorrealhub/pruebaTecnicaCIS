package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos de entrada de una simulación (ver "Modelo de datos" en spec/spec.md).
 * {@code motivoSolicitado} se mantiene como texto crudo, no como {@link Motivo}: un motivo
 * inválido (p. ej. "CA" o "XX") es una entrada de negocio válida que debe resolverse como
 * {@link CodigoResultado#R01}, no rechazarse antes de llegar al simulador.
 */
public record SolicitudRetiroParcial(
        LocalDate fechaRadicacion,
        String motivoSolicitado,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        long valorMatricula,
        long montoSolicitado
) {
}
