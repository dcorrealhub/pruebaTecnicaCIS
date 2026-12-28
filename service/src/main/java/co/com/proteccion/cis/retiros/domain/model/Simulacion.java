package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Simulacion(
        UUID id,
        LocalDate fechaRadicacion,
        String motivo,
        BigDecimal montoSolicitado,
        ResultadoSimulacion resultado,
        Instant creadaEn) {

    /** Omite los montos para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "Simulacion[id=" + id + ", codigo=" + resultado.codigo() + "]";
    }
}
