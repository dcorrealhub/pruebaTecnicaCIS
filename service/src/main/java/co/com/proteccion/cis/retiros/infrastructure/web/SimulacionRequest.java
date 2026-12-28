package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Los límites {@code @DecimalMin/@DecimalMax} complementan a {@code @Digits}, que desborda con
 * exponentes extremos (p. ej. 1E2147483647).
 */
public record SimulacionRequest(
        @NotNull(message = OBLIGATORIO) @AnioValido @JsonDeserialize(using = FechaTextoIso.class) LocalDate fechaRadicacion,
        // El motivo no se restringe a VI/ED: uno desconocido es un R01 del negocio.
        @NotBlank(message = OBLIGATORIO)
        @Size(max = 2, message = "debe tener 1 o 2 caracteres")
        @Pattern(regexp = "[^\\p{Cc}\\p{Cs}]*", message = "contiene caracteres no permitidos")
        String motivo,
        @NotNull(message = OBLIGATORIO) @AnioValido @JsonDeserialize(using = FechaTextoIso.class) LocalDate fechaAfiliacion,
        @NotNull(message = OBLIGATORIO)
        @DecimalMin(value = "0", message = NO_NEGATIVO)
        @DecimalMax(value = "9999999999999.99", message = FORMATO_DECIMAL)
        @Digits(integer = 13, fraction = 2, message = FORMATO_DECIMAL)
        BigDecimal saldoDisponible,
        @NotNull(message = OBLIGATORIO)
        @DecimalMin(value = "0", message = NO_NEGATIVO)
        @DecimalMax(value = "9999999999999.99", message = FORMATO_DECIMAL)
        @Digits(integer = 13, fraction = 2, message = FORMATO_DECIMAL)
        BigDecimal valorEmbargos,
        @NotNull(message = OBLIGATORIO)
        @DecimalMin(value = "0", message = NO_NEGATIVO)
        @DecimalMax(value = MAXIMO_ENTERO, message = FORMATO_ENTERO)
        @Digits(integer = 13, fraction = 0, message = FORMATO_ENTERO)
        BigDecimal valorMatricula,
        // Admite valores <= 0: el negocio responde R04.
        @NotNull(message = OBLIGATORIO)
        @DecimalMin(value = "-" + MAXIMO_ENTERO, message = FORMATO_ENTERO)
        @DecimalMax(value = MAXIMO_ENTERO, message = FORMATO_ENTERO)
        @Digits(integer = 13, fraction = 0, message = FORMATO_ENTERO)
        BigDecimal montoSolicitado) {

    private static final String OBLIGATORIO = "es obligatorio";
    private static final String NO_NEGATIVO = "no puede ser negativo";
    private static final String FORMATO_DECIMAL = "admite máximo 13 enteros y 2 decimales";
    private static final String FORMATO_ENTERO = "debe ser un entero de máximo 13 dígitos";
    private static final String MAXIMO_ENTERO = "9999999999999";

    SolicitudRetiro aSolicitud() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                entero(valorMatricula), entero(montoSolicitado));
    }

    /** Escala 0 (1E3 -> 1000); la validación ya garantizó que no hay decimales. */
    private static BigDecimal entero(BigDecimal valor) {
        return valor.setScale(0, RoundingMode.UNNECESSARY);
    }

    /** Omite saldo, embargos y montos para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "SimulacionRequest[fechaRadicacion=" + fechaRadicacion + "]";
    }

    /** Solo texto AAAA-MM-DD: Jackson, aun en modo estricto, acepta arreglos [2026,3,10]. */
    public static class FechaTextoIso extends JsonDeserializer<LocalDate> {
        @Override
        public LocalDate deserialize(JsonParser parser, DeserializationContext contexto) throws IOException {
            if (!parser.hasToken(JsonToken.VALUE_STRING)) {
                return (LocalDate) contexto.handleUnexpectedToken(LocalDate.class, parser);
            }
            try {
                return LocalDate.parse(parser.getText());
            } catch (DateTimeParseException e) {
                return (LocalDate) contexto.handleWeirdStringValue(LocalDate.class, parser.getText(),
                        "se espera AAAA-MM-DD");
            }
        }
    }

    /** Fuera de los años 0001-9999 la base de datos no puede guardar la fecha. */
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = ValidadorAnio.class)
    public @interface AnioValido {
        String message() default "el año debe estar entre 0001 y 9999";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    public static class ValidadorAnio implements ConstraintValidator<AnioValido, LocalDate> {
        @Override
        public boolean isValid(LocalDate fecha, ConstraintValidatorContext contexto) {
            return fecha == null || fecha.getYear() >= 1 && fecha.getYear() <= 9999;
        }
    }
}
