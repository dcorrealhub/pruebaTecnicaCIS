package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Contrato HTTP y validaciones estructurales según longitudes/tipos DDS.
 */
public record SolicitudSimulacionRequest(
        @NotBlank @Size(max = 10) @Pattern(regexp = "^[^\\x00]*$") String idSolicitud,
        @NotNull LocalDate fechaRadicacion,
        @NotNull @Size(min = 2, max = 2) @Pattern(regexp = "^[^\\x00]*$") String motivo,
        @NotNull LocalDate fechaAfiliacion,
        @NotNull @Digits(integer = 13, fraction = 2) BigDecimal saldoDisponible,
        @NotNull @Digits(integer = 13, fraction = 2) BigDecimal valorEmbargos,
        @NotNull @Digits(integer = 13, fraction = 0) BigDecimal valorMatricula,
        @NotNull @Digits(integer = 13, fraction = 0) BigDecimal montoSolicitado) {

    @AssertTrue(message = "Las fechas deben estar entre 0001-01-01 y 9999-12-31.")
    public boolean isRangoFechasDdsAdmitido() {
        return fechaDdsAdmitida(fechaRadicacion) && fechaDdsAdmitida(fechaAfiliacion);
    }

    private static boolean fechaDdsAdmitida(LocalDate fecha) {
        return fecha == null || (fecha.getYear() >= 1 && fecha.getYear() <= 9999);
    }

    public SolicitudRetiro aDominio() {
        return new SolicitudRetiro(
                idSolicitud,
                fechaRadicacion,
                motivo,
                fechaAfiliacion,
                saldoDisponible,
                valorEmbargos,
                valorMatricula,
                montoSolicitado);
    }
}
