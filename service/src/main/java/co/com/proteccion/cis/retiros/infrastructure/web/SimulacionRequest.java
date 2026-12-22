package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cuerpo de la solicitud. Las precisiones son las del archivo RETCESPF.
 *
 * <p>El monto solicitado admite cero y negativos porque el dominio debe responder R04.
 */
public record SimulacionRequest(
        @NotNull LocalDate fechaRadicacion,
        @NotNull @Pattern(regexp = "[A-Za-z0-9]{1,2}") String motivo,
        @NotNull LocalDate fechaAfiliacion,
        @NotNull @PositiveOrZero @DecimalMax(MAXIMO_CENTAVOS) @Digits(integer = 13, fraction = 2)
        BigDecimal saldoDisponible,
        @NotNull @PositiveOrZero @DecimalMax(MAXIMO_CENTAVOS) @Digits(integer = 13, fraction = 2)
        BigDecimal valorEmbargos,
        @NotNull @PositiveOrZero @DecimalMax(MAXIMO_PESOS) @Digits(integer = 13, fraction = 0)
        BigDecimal valorMatricula,
        @NotNull @DecimalMin("-" + MAXIMO_PESOS) @DecimalMax(MAXIMO_PESOS) @Digits(integer = 13, fraction = 0)
        BigDecimal montoSolicitado) {

    // @Digits no basta: con un exponente extremo, como 1E2147483647, su cálculo interno se desborda y pasa.
    private static final String MAXIMO_PESOS = "9999999999999";
    private static final String MAXIMO_CENTAVOS = MAXIMO_PESOS + ".99";
    private static final int ANIO_MINIMO = 1;
    private static final int ANIO_MAXIMO = 9999;

    /** El rango es el de una fecha *ISO del AS400; fuera de él la base de datos podría fallar. */
    @AssertTrue
    public boolean isFechasEnRango() {
        return enRango(fechaRadicacion) && enRango(fechaAfiliacion);
    }

    private static boolean enRango(LocalDate fecha) {
        return fecha == null || (fecha.getYear() >= ANIO_MINIMO && fecha.getYear() <= ANIO_MAXIMO);
    }

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion,
                saldoDisponible, valorEmbargos, valorMatricula, montoSolicitado);
    }
}
