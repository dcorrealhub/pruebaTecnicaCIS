package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Datos de entrada de una simulación. Fija los decimales de cada monto para que lo guardado y lo
 * respondido sean idénticos; si un valor no cabe en esos decimales falla, no lo redondea.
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
        saldoDisponible = saldoDisponible.setScale(2, RoundingMode.UNNECESSARY);
        valorEmbargos = valorEmbargos.setScale(2, RoundingMode.UNNECESSARY);
        valorMatricula = valorMatricula.setScale(0, RoundingMode.UNNECESSARY);
        montoSolicitado = montoSolicitado.setScale(0, RoundingMode.UNNECESSARY);
    }
}
