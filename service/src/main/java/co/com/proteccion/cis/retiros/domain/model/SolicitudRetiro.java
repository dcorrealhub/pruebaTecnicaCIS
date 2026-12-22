package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Datos de entrada de una simulación.
 *
 * <p>El motivo se conserva como texto porque un motivo desconocido no es un error de entrada: produce el
 * resultado {@link CodigoResultado#R01}.
 */
public record SolicitudRetiro(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    public SolicitudRetiro {
        Objects.requireNonNull(fechaRadicacion, "fechaRadicacion");
        Objects.requireNonNull(motivo, "motivo");
        Objects.requireNonNull(fechaAfiliacion, "fechaAfiliacion");
        Objects.requireNonNull(saldoDisponible, "saldoDisponible");
        Objects.requireNonNull(valorEmbargos, "valorEmbargos");
        Objects.requireNonNull(valorMatricula, "valorMatricula");
        Objects.requireNonNull(montoSolicitado, "montoSolicitado");
    }
}
