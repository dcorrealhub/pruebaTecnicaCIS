package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Datos de una solicitud. El motivo es texto porque uno no válido es un rechazo (R01), no un error.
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

    /** RN-08: meses de calendario entre afiliación y radicación. No mira el día. */
    public int mesesDeAntiguedad() {
        return (fechaRadicacion.getYear() - fechaAfiliacion.getYear()) * 12
                + (fechaRadicacion.getMonthValue() - fechaAfiliacion.getMonthValue());
    }

    /** No muestra ningún dato: un log accidental expondría información financiera. */
    @Override
    public String toString() {
        return "SolicitudRetiro[datos omitidos]";
    }
}
