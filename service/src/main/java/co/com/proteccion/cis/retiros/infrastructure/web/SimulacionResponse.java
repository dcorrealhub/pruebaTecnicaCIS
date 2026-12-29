package co.com.proteccion.cis.retiros.infrastructure.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import co.com.proteccion.cis.retiros.application.query.SimulacionConsultada;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;

/** Respuesta del GET. El motivo y los importes no aparecen en el JSON si el perfil no puede verlos. */
record SimulacionResponse(
        UUID id,
        CodigoResultado codigoResultado,
        String descripcion,
        @JsonInclude(Include.NON_NULL) String motivo,
        LocalDate fechaRadicacion,
        LocalDate fechaAfiliacion,
        LocalDate fechaValoracion,
        @JsonInclude(Include.NON_NULL) @JsonUnwrapped ImportesResponse importes) {

    record ImportesResponse(
            BigDecimal saldoDisponible,
            BigDecimal valorEmbargos,
            BigDecimal valorMatricula,
            BigDecimal montoSolicitado,
            BigDecimal montoAprobado) {

        static ImportesResponse desde(SimulacionConsultada.Importes i) {
            return new ImportesResponse(
                    i.saldoDisponible(), i.valorEmbargos(), i.valorMatricula(), i.montoSolicitado(), i.montoAprobado());
        }

        /** Sin valores, para que no lleguen a los logs. */
        @Override
        public String toString() {
            return "ImportesResponse[***]";
        }
    }

    static SimulacionResponse desde(SimulacionConsultada s) {
        return new SimulacionResponse(
                s.id(),
                s.codigo(),
                s.codigo().descripcion(),
                s.motivo().orElse(null),
                s.fechaRadicacion(),
                s.fechaAfiliacion(),
                s.fechaValoracion(),
                s.importes().map(ImportesResponse::desde).orElse(null));
    }

    /** Sin importes, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "SimulacionResponse[id=" + id + "]";
    }
}
