package co.com.proteccion.cis.retiros.application.query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;

/** Lo que el usuario puede ver de una simulación. Lo que su perfil no permite llega vacío (SEG-04). */
public record SimulacionConsultada(
        UUID id,
        CodigoResultado codigo,
        Optional<String> motivo,
        LocalDate fechaRadicacion,
        LocalDate fechaAfiliacion,
        LocalDate fechaValoracion,
        Optional<Importes> importes) {

    public record Importes(
            BigDecimal saldoDisponible,
            BigDecimal valorEmbargos,
            BigDecimal valorMatricula,
            BigDecimal montoSolicitado,
            BigDecimal montoAprobado) {

        /** Sin valores, para que no lleguen a los logs. */
        @Override
        public String toString() {
            return "Importes[***]";
        }
    }
}
