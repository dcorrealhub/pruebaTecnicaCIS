package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Modelo de lectura de una simulación guardada. */
public record SimulacionVista(
        UUID id,
        LocalDate fechaRadicacion,
        String motivo,
        BigDecimal montoSolicitado,
        CodigoResultado codigo,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        Instant creadaEn) {

    /** Omite los montos para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "SimulacionVista[id=" + id + ", codigo=" + codigo + "]";
    }
}
