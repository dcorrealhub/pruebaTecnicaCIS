package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Comando (lado de escritura): simular y registrar un retiro parcial. */
public record SimularRetiroCommand(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion,
                saldoDisponible, valorEmbargos, valorMatricula, montoSolicitado);
    }
}
