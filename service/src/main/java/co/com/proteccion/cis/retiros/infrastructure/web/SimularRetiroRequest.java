package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cuerpo de la petición de simulación. Valida solo el formato: un motivo desconocido o un monto
 * menor o igual a cero son rechazos de negocio (R01 y R04), no errores de la petición.
 */
record SimularRetiroRequest(
        @NotNull(message = OBLIGATORIO)
        @JsonDeserialize(using = FechaIsoDeserializer.class)
        LocalDate fechaRadicacion,

        @NotNull(message = OBLIGATORIO)
        @Pattern(regexp = "[A-Za-z0-9]{1,2}", message = "debe tener 1 o 2 letras o números")
        @JsonDeserialize(using = TextoEstrictoDeserializer.class)
        String motivo,

        @NotNull(message = OBLIGATORIO)
        @JsonDeserialize(using = FechaIsoDeserializer.class)
        LocalDate fechaAfiliacion,

        @NotNull(message = OBLIGATORIO)
        @PositiveOrZero(message = NO_NEGATIVO)
        @Digits(integer = 13, fraction = 2, message = "admite hasta 13 enteros y 2 decimales")
        @JsonDeserialize(using = DecimalEstrictoDeserializer.class)
        BigDecimal saldoDisponible,

        @NotNull(message = OBLIGATORIO)
        @PositiveOrZero(message = NO_NEGATIVO)
        @Digits(integer = 13, fraction = 2, message = "admite hasta 13 enteros y 2 decimales")
        @JsonDeserialize(using = DecimalEstrictoDeserializer.class)
        BigDecimal valorEmbargos,

        @NotNull(message = OBLIGATORIO)
        @PositiveOrZero(message = NO_NEGATIVO)
        @Digits(integer = 13, fraction = 0, message = "admite hasta 13 enteros, sin decimales")
        @JsonDeserialize(using = DecimalEstrictoDeserializer.class)
        BigDecimal valorMatricula,

        @NotNull(message = OBLIGATORIO)
        @Digits(integer = 13, fraction = 0, message = "admite hasta 13 enteros, sin decimales")
        @JsonDeserialize(using = DecimalEstrictoDeserializer.class)
        BigDecimal montoSolicitado) {

    private static final String OBLIGATORIO = "es obligatorio";
    private static final String NO_NEGATIVO = "no puede ser negativo";

    SolicitudRetiro aDominio() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                valorMatricula, montoSolicitado);
    }
}
