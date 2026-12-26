package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cuerpo del POST. Solo valida formato (sección 5.3): un motivo desconocido o un monto no positivo son
 * válidos aquí y el dominio los rechaza. Los mensajes nombran el campo y nunca su valor.
 */
record SimulacionRequest(
        @NotNull(message = "fechaRadicacion es obligatoria")
        @JsonDeserialize(using = FechaIsoEstricta.class)
        LocalDate fechaRadicacion,

        @NotNull(message = "motivo es obligatorio")
        @Size(max = 2, message = "motivo admite máximo 2 caracteres")
        @Pattern(regexp = "[^\\p{Cc}\\p{Cs}]*", message = "motivo tiene caracteres no admitidos")
        String motivo,

        @NotNull(message = "fechaAfiliacion es obligatoria")
        @JsonDeserialize(using = FechaIsoEstricta.class)
        LocalDate fechaAfiliacion,

        @NotNull(message = "saldoDisponible es obligatorio")
        @Monto(decimales = 2, message = "saldoDisponible debe ser 0 o mayor, con máximo 13 enteros y 2 decimales")
        BigDecimal saldoDisponible,

        @NotNull(message = "valorEmbargos es obligatorio")
        @Monto(decimales = 2, message = "valorEmbargos debe ser 0 o mayor, con máximo 13 enteros y 2 decimales")
        BigDecimal valorEmbargos,

        @Monto(message = "valorMatricula debe ser un entero de 0 o mayor, con máximo 13 dígitos")
        BigDecimal valorMatricula,

        @NotNull(message = "montoSolicitado es obligatorio")
        @Monto(admiteNegativos = true, message = "montoSolicitado debe ser un entero de máximo 13 dígitos")
        BigDecimal montoSolicitado) {

    @AssertTrue(message = "valorMatricula es obligatorio para el motivo ED")
    public boolean isMatriculaInformada() {
        return valorMatricula != null || !Motivo.EDUCACION.codigo().equals(motivo);
    }

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                valorMatricula == null ? BigDecimal.ZERO : valorMatricula, montoSolicitado);
    }
}
