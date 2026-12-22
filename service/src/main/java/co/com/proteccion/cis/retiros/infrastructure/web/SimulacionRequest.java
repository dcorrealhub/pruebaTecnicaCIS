package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Cuerpo del POST. La validación estructural vive en {@link SolicitudRetiro}. */
record SimulacionRequest(
        @JsonFormat(lenient = OptBoolean.FALSE) LocalDate fechaRadicacion,
        String motivo,
        @JsonFormat(lenient = OptBoolean.FALSE) LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                valorMatricula, montoSolicitado);
    }

    /** Spring escribe este texto en DEBUG al leer el cuerpo. */
    @Override
    public String toString() {
        return "SimulacionRequest[datos omitidos]";
    }
}
