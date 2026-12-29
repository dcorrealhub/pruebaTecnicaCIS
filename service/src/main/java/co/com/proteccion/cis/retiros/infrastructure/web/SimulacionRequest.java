package co.com.proteccion.cis.retiros.infrastructure.web;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

import jakarta.validation.constraints.NotNull;

/** Cuerpo del POST. Los límites de cada campo y la matrícula de educación los valida {@link SolicitudRetiro}. */
record SimulacionRequest(
        @NotNull @JsonDeserialize(using = LecturaEstricta.Fecha.class) LocalDate fechaRadicacion,
        @NotNull @JsonDeserialize(using = LecturaEstricta.Texto.class) String motivo,
        @NotNull @JsonDeserialize(using = LecturaEstricta.Fecha.class) LocalDate fechaAfiliacion,
        @NotNull BigDecimal saldoDisponible,
        @NotNull BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        @NotNull BigDecimal montoSolicitado) {

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(
                fechaRadicacion, motivo, fechaAfiliacion,
                saldoDisponible, valorEmbargos, valorMatricula, montoSolicitado);
    }

    /** Sin importes, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "SimulacionRequest[motivo=" + motivo + "]";
    }
}
