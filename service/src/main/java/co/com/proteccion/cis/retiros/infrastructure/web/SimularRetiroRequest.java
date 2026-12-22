package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cuerpo del POST. Valida el FORMATO según el DDS de RETCESPF (spec 3.1).
 * Un monto ≤ 0 o un motivo desconocido NO son errores de formato: el dominio responde R04/R01 (spec 6).
 */
public record SimularRetiroRequest(

        @NotNull(message = "La fecha de radicación es obligatoria")
        LocalDate fechaRadicacion,

        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 2, message = "El motivo tiene máximo 2 caracteres")
        String motivo,

        @NotNull(message = "La fecha de afiliación es obligatoria")
        LocalDate fechaAfiliacion,

        @NotNull(message = "El saldo disponible es obligatorio")
        @PositiveOrZero(message = "El saldo disponible no puede ser negativo")
        @Digits(integer = 13, fraction = 2, message = "El saldo admite 13 enteros y 2 decimales")
        BigDecimal saldoDisponible,

        @NotNull(message = "El valor de embargos es obligatorio (0 si no hay)")
        @PositiveOrZero(message = "El valor de embargos no puede ser negativo")
        @Digits(integer = 13, fraction = 2, message = "Los embargos admiten 13 enteros y 2 decimales")
        BigDecimal valorEmbargos,

        @NotNull(message = "El valor de matrícula es obligatorio (0 si no aplica)")
        @PositiveOrZero(message = "El valor de matrícula no puede ser negativo")
        @Digits(integer = 13, fraction = 0, message = "La matrícula es un valor entero en pesos")
        BigDecimal valorMatricula,

        @NotNull(message = "El monto solicitado es obligatorio")
        @Digits(integer = 13, fraction = 0, message = "El monto solicitado es un valor entero en pesos")
        BigDecimal montoSolicitado) {

    /** CB-12: la afiliación no puede ser posterior a la radicación. */
    @AssertTrue(message = "La fecha de afiliación no puede ser posterior a la fecha de radicación")
    public boolean isFechasCoherentes() {
        return fechaAfiliacion == null || fechaRadicacion == null || !fechaAfiliacion.isAfter(fechaRadicacion);
    }

    SimularRetiroCommand aComando() {
        return new SimularRetiroCommand(fechaRadicacion, motivo, fechaAfiliacion,
                saldoDisponible, valorEmbargos, valorMatricula, montoSolicitado);
    }
}
