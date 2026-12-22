package co.com.proteccion.cis.retiros.application.query;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Modelo de lectura de una simulación. No pasa por las reglas del dominio: muestra lo que se guardó. */
public record SimulacionDetalle(
        UUID id,
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado,
        String codigoResultado,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        Instant fechaCreacion) {
}
