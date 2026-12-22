package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entrada de la simulación, con los tamaños de RETCESPF. Aquí solo se valida la forma: un monto
 * menor o igual a 0 y un motivo desconocido llegan al dominio, que responde R04 y R01.
 *
 * <p>Los límites van por comparación y no solo con {@code @Digits}, que se desborda con exponentes
 * enormes como 1e2147483647 y los deja pasar.
 */
record SimulacionRequest(
        @NotNull @JsonFormat(pattern = FORMATO_FECHA, lenient = OptBoolean.FALSE) LocalDate fechaRadicacion,
        @NotNull @Size(max = 2) @Pattern(regexp = SIN_CONTROL, message = "no admite caracteres de control") String motivo,
        @NotNull @JsonFormat(pattern = FORMATO_FECHA, lenient = OptBoolean.FALSE) LocalDate fechaAfiliacion,
        @NotNull @PositiveOrZero @DecimalMax(MAXIMO_15_2) @Digits(integer = 13, fraction = 2) BigDecimal saldoDisponible,
        @NotNull @PositiveOrZero @DecimalMax(MAXIMO_15_2) @Digits(integer = 13, fraction = 2) BigDecimal valorEmbargos,
        @NotNull @PositiveOrZero @DecimalMax(MAXIMO_13_0) @Digits(integer = 13, fraction = 0) BigDecimal valorMatricula,
        @NotNull @DecimalMin("-" + MAXIMO_13_0) @DecimalMax(MAXIMO_13_0) @Digits(integer = 13, fraction = 0)
        BigDecimal montoSolicitado) {

    private static final String FORMATO_FECHA = "uuuu-MM-dd";
    private static final String SIN_CONTROL = "\\P{Cntrl}*";
    private static final String MAXIMO_15_2 = "9999999999999.99";
    private static final String MAXIMO_13_0 = "9999999999999";
    private static final int ANIO_MINIMO = 1;
    private static final int ANIO_MAXIMO = 9999;

    @AssertTrue(message = "las fechas deben tener un año entre 0001 y 9999")
    boolean isFechasEnRango() {
        return enRango(fechaRadicacion) && enRango(fechaAfiliacion);
    }

    /** Los pesos enteros se llevan a escala 0: 1.3e6 y 1300000 deben responder igual. */
    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible,
                valorEmbargos, valorMatricula.setScale(0), montoSolicitado.setScale(0));
    }

    /** Las fechas ausentes ya las reporta {@code @NotNull}. */
    private static boolean enRango(LocalDate fecha) {
        return fecha == null || (fecha.getYear() >= ANIO_MINIMO && fecha.getYear() <= ANIO_MAXIMO);
    }
}
