package co.com.proteccion.cis.retiros.infrastructure.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * El patrón de {@code motivo} solo valida la forma (dos letras mayúsculas), no si es un
 * motivo soportado: un motivo como "CA" o "XX" es una respuesta de negocio (R01), no un
 * error HTTP 400 — ver spec/spec.md, Regla 1. Por la misma razón, {@code montoSolicitado}
 * no tiene una cota mínima aquí: un monto inválido es R04, no un 400.
 */
public record SimularRetiroParcialRequest(
        @NotNull LocalDate fechaRadicacion,

        @NotNull
        @Pattern(regexp = "^[A-Z]{2}$", message = "debe tener exactamente dos letras mayúsculas")
        String motivo,

        @NotNull LocalDate fechaAfiliacion,

        @NotNull
        @DecimalMin(value = "0.00", message = "no puede ser negativo")
        BigDecimal saldoDisponible,

        @NotNull
        @DecimalMin(value = "0.00", message = "no puede ser negativo")
        BigDecimal valorEmbargos,

        @NotNull
        @PositiveOrZero
        Long valorMatricula,

        @NotNull
        Long montoSolicitado
) {
}
