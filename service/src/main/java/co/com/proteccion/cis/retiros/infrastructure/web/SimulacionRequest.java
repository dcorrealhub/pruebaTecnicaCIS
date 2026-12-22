package co.com.proteccion.cis.retiros.infrastructure.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.Stream;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Entrada del comando. Aquí solo se valida el formato: el motivo desconocido (R01) y el monto menor o igual a
 * cero (R04) son resultados de negocio. Los límites de dígitos son los del registro legado.
 */
public record SimulacionRequest(
        @NotNull LocalDate fechaRadicacion,
        @NotNull @Size(max = 2) @Pattern(regexp = SIN_CARACTER_NULO) String motivo,
        @NotNull LocalDate fechaAfiliacion,
        @NotNull @PositiveOrZero @Digits(integer = DIGITOS_ENTEROS, fraction = 2) BigDecimal saldoDisponible,
        @NotNull @PositiveOrZero @Digits(integer = DIGITOS_ENTEROS, fraction = 2) BigDecimal valorEmbargos,
        @NotNull @PositiveOrZero @Digits(integer = DIGITOS_ENTEROS, fraction = 0) BigDecimal valorMatricula,
        @NotNull @Digits(integer = DIGITOS_ENTEROS, fraction = 0) BigDecimal montoSolicitado) {

    private static final int DIGITOS_ENTEROS = 13;
    /** PostgreSQL no admite el carácter nulo en columnas de texto. */
    private static final String SIN_CARACTER_NULO = "[^\\x00]*";
    private static final int ANIO_MINIMO = 1;
    private static final int ANIO_MAXIMO = 9999;

    /** Fechas ISO de cuatro dígitos; años mayores desbordan el cálculo de la fecha y la base de datos. */
    @AssertTrue
    boolean isFechasEnRango() {
        return enRango(fechaRadicacion) && enRango(fechaAfiliacion);
    }

    private static boolean enRango(LocalDate fecha) {
        return fecha == null || fecha.getYear() >= ANIO_MINIMO && fecha.getYear() <= ANIO_MAXIMO;
    }

    /**
     * Repite en {@code long} el límite de enteros de {@code @Digits}, que resta en {@code int} y se desborda con
     * exponentes extremos.
     */
    @AssertTrue
    boolean isMontosEnRango() {
        return Stream.of(saldoDisponible, valorEmbargos, valorMatricula, montoSolicitado)
                .allMatch(SimulacionRequest::cabeEnElRegistro);
    }

    private static boolean cabeEnElRegistro(BigDecimal monto) {
        return monto == null || (long) monto.precision() - monto.scale() <= DIGITOS_ENTEROS;
    }

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                valorMatricula, montoSolicitado);
    }

    /** Omite los montos para que no lleguen a un log por accidente. */
    @Override
    public String toString() {
        return "SimulacionRequest[fechaRadicacion=" + fechaRadicacion + "]";
    }
}
