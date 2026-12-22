package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Datos de entrada de una simulación. No contiene datos que identifiquen al afiliado. */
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

    /** Omite los montos para que no lleguen a un log por accidente. */
    @Override
    public String toString() {
        return "SolicitudRetiro[fechaRadicacion=" + fechaRadicacion + "]";
    }
}
