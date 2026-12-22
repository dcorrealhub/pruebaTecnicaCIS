package co.com.proteccion.cis.retiros.application.command;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SimularRetiroParcialCommand(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        long valorMatricula,
        long montoSolicitado
) {
}
