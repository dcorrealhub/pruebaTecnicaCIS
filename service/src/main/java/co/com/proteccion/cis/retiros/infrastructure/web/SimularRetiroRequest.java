package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudInvalidaException;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Cuerpo del POST. Aquí se exige la presencia de los campos; los rangos los valida el dominio. */
record SimularRetiroRequest(
        @NotNull @JsonDeserialize(using = FechaIsoDeserializer.class) LocalDate fechaRadicacion,
        @NotNull String motivo,
        @NotNull @JsonDeserialize(using = FechaIsoDeserializer.class) LocalDate fechaAfiliacion,
        @NotNull BigDecimal saldoDisponible,
        @NotNull BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        @NotNull BigDecimal montoSolicitado) {

    private static final String EDUCACION = "ED";

    SolicitudRetiro aDominio() {
        if (valorMatricula == null && EDUCACION.equals(motivo)) {
            throw new SolicitudInvalidaException("valorMatricula es obligatorio para el motivo ED");
        }
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                valorMatricula == null ? BigDecimal.ZERO : valorMatricula, montoSolicitado);
    }
}
