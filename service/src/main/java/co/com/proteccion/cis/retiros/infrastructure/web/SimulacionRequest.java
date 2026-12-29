package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Cuerpo de la solicitud. Valida solo la forma de los datos (spec, sección 4): un motivo desconocido o un monto
 * en cero son entradas válidas que el dominio rechaza con su código.
 */
@SolicitudCoherente
public record SimulacionRequest(
        @NotNull(message = OBLIGATORIO)
        @JsonFormat(pattern = FECHA_ISO, lenient = OptBoolean.FALSE)
        LocalDate fechaRadicacion,

        @NotNull(message = OBLIGATORIO)
        @Size(min = 1, max = 2, message = "debe tener 1 o 2 caracteres")
        @Pattern(regexp = "\\P{C}*", message = "contiene caracteres no permitidos")
        String motivo,

        @NotNull(message = OBLIGATORIO)
        @JsonFormat(pattern = FECHA_ISO, lenient = OptBoolean.FALSE)
        LocalDate fechaAfiliacion,

        @NotNull(message = OBLIGATORIO)
        @DecimalMin(value = "0", message = NO_NEGATIVO)
        @Digits(integer = 13, fraction = 2, message = DECIMAL)
        BigDecimal saldoDisponible,

        @NotNull(message = OBLIGATORIO)
        @DecimalMin(value = "0", message = NO_NEGATIVO)
        @Digits(integer = 13, fraction = 2, message = DECIMAL)
        BigDecimal valorEmbargos,

        @DecimalMin(value = "0", message = NO_NEGATIVO)
        @Digits(integer = 13, fraction = 0, message = ENTERO)
        BigDecimal valorMatricula,

        @NotNull(message = OBLIGATORIO)
        @Digits(integer = 13, fraction = 0, message = ENTERO)
        BigDecimal montoSolicitado) {

    static final String OBLIGATORIO = "es obligatorio";
    private static final String FECHA_ISO = "uuuu-MM-dd";
    private static final String NO_NEGATIVO = "no puede ser negativo";
    private static final String DECIMAL = "admite hasta 13 enteros y 2 decimales";
    private static final String ENTERO = "debe ser un entero de hasta 13 dígitos";

    boolean faltaMatricula() {
        return Motivo.ED.name().equals(motivo) && valorMatricula == null;
    }

    boolean afiliacionPosteriorARadicacion() {
        return fechaAfiliacion != null && fechaRadicacion != null && fechaAfiliacion.isAfter(fechaRadicacion);
    }

    /** Pasa al dominio con la escala de los campos del legado. La validación ya garantiza que no hay redondeo. */
    SolicitudRetiro aDominio() {
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion,
                saldoDisponible.setScale(2, RoundingMode.UNNECESSARY),
                valorEmbargos.setScale(2, RoundingMode.UNNECESSARY),
                (valorMatricula == null ? BigDecimal.ZERO : valorMatricula).setScale(0, RoundingMode.UNNECESSARY),
                montoSolicitado.setScale(0, RoundingMode.UNNECESSARY));
    }
}
