package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import jakarta.validation.constraints.AssertTrue;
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
        @NotNull BigDecimal saldoDisponible,
        @NotNull BigDecimal valorEmbargos,
        @NotNull BigDecimal valorMatricula,
        @NotNull BigDecimal montoSolicitado) {

    @AssertTrue(message = "Las fechas deben estar entre 0001-01-01 y 9999-12-31.")
    public boolean isRangoFechasDdsAdmitido() {
        return fechaDdsAdmitida(fechaRadicacion) && fechaDdsAdmitida(fechaAfiliacion);
    }

    @AssertTrue(message = "Los importes deben respetar la precisión y escala DDS.")
    public boolean isMagnitudesNumericasDdsAdmitidas() {
        return magnitudDdsAdmitida(saldoDisponible, 13, 2)
                && magnitudDdsAdmitida(valorEmbargos, 13, 2)
                && magnitudDdsAdmitida(valorMatricula, 13, 0)
                && magnitudDdsAdmitida(montoSolicitado, 13, 0);
    }

    private static boolean fechaDdsAdmitida(LocalDate fecha) {
        return fecha == null || (fecha.getYear() >= 1 && fecha.getYear() <= 9999);
    }

    private static boolean magnitudDdsAdmitida(BigDecimal valor, int digitosEnteros, int digitosDecimales) {
        if (valor == null) {
            return true;
        }
        if (valor.scale() > digitosDecimales) {
            return false;
        }
        long digitosEnterosDelValor = Math.max(0L, (long) valor.precision() - valor.scale());
        return digitosEnterosDelValor <= digitosEnteros;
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
