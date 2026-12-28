package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SolicitudRetiro(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    /** Omite saldo, embargos y montos para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "SolicitudRetiro[fechaRadicacion=" + fechaRadicacion + ", motivo=" + motivo + "]";
    }
}
