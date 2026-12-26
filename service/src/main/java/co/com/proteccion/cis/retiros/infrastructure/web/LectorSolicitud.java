package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Valida el formato del cuerpo (spec 10.2) y lo traduce a una solicitud. Lee campo a campo para
 * informar todos los errores juntos. Los campos desconocidos se ignoran (C-17).
 */
final class LectorSolicitud {

    private static final Pattern FORMATO_FECHA = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final int MAXIMO_ENTEROS = 13;
    private static final int MAXIMO_MOTIVO = 2;

    private final JsonNode cuerpo;
    private final List<ErrorCampo> errores = new ArrayList<>();

    private LectorSolicitud(JsonNode cuerpo) {
        this.cuerpo = cuerpo;
    }

    static SolicitudRetiro leer(JsonNode cuerpo) {
        if (!cuerpo.isObject()) {
            throw new PeticionInvalidaException(List.of());
        }
        return new LectorSolicitud(cuerpo).leer();
    }

    private SolicitudRetiro leer() {
        LocalDate fechaRadicacion = fecha("fechaRadicacion");
        String motivo = motivo();
        LocalDate fechaAfiliacion = fecha("fechaAfiliacion");
        BigDecimal saldoDisponible = numero("saldoDisponible", 2);
        BigDecimal valorEmbargos = numero("valorEmbargos", 2);
        BigDecimal valorMatricula = matricula(motivo);
        BigDecimal montoSolicitado = numero("montoSolicitado", 0);
        if (!errores.isEmpty()) {
            throw new PeticionInvalidaException(errores);
        }
        return new SolicitudRetiro(fechaRadicacion, motivo, fechaAfiliacion,
                saldoDisponible, valorEmbargos, valorMatricula, montoSolicitado);
    }

    /** C-1: obligatoria solo en ED; en los demás motivos, ausente equivale a 0. */
    private BigDecimal matricula(String motivo) {
        if (cuerpo.hasNonNull("valorMatricula")) {
            return numero("valorMatricula", 0);
        }
        return Motivo.ED.name().equals(motivo)
                ? invalido("valorMatricula", "Es obligatorio cuando el motivo es ED.")
                : BigDecimal.ZERO;
    }

    private String motivo() {
        JsonNode valor = obligatorio("motivo");
        if (valor == null) {
            return null;
        }
        if (!valor.isTextual() || valor.textValue().length() > MAXIMO_MOTIVO) {
            return invalido("motivo", "Debe ser un texto de máximo 2 caracteres.");
        }
        String motivo = valor.textValue();
        // C-14: PostgreSQL no guarda U+0000 y medio carácter (surrogate suelto) no es UTF-8 válido.
        boolean noSePuedeGuardar = motivo.codePoints()
                .anyMatch(c -> c == 0 || (c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE));
        return noSePuedeGuardar ? invalido("motivo", "Contiene caracteres no admitidos.") : motivo;
    }

    private LocalDate fecha(String campo) {
        JsonNode valor = obligatorio(campo);
        if (valor == null) {
            return null;
        }
        if (valor.isTextual() && FORMATO_FECHA.matcher(valor.textValue()).matches()) {
            try {
                LocalDate fecha = LocalDate.parse(valor.textValue());
                if (fecha.getYear() > 0) { // C-9
                    return fecha;
                }
            } catch (DateTimeParseException error) {
                // Fecha inexistente, como 2026-02-30: se informa abajo, sin propagar el valor.
            }
        }
        return invalido(campo, "Debe ser una fecha válida con formato AAAA-MM-DD.");
    }

    private BigDecimal numero(String campo, int decimales) {
        JsonNode valor = obligatorio(campo);
        if (valor == null) {
            return null;
        }
        if (!valor.isNumber()) {
            return invalido(campo, "Debe ser un número.");
        }
        BigDecimal numero = valor.decimalValue();
        if (numero.signum() == 0) {
            return BigDecimal.ZERO; // Un cero puede traer un exponente enorme: no se normaliza.
        }
        String mensaje = decimales == 0
                ? "Debe tener máximo 13 dígitos enteros y ningún decimal."
                : "Debe tener máximo 13 dígitos enteros y " + decimales + " decimales.";
        // Se cuentan los dígitos sin expandir el número: 1E+999999999 tiene mil millones de dígitos.
        // Va antes de quitar ceros, porque con 100E2147483647 stripTrailingZeros() se desborda.
        long enteros = (long) numero.precision() - numero.scale();
        if (enteros > MAXIMO_ENTEROS) {
            return invalido(campo, mensaje);
        }
        BigDecimal sinCeros = numero.stripTrailingZeros();
        if (sinCeros.scale() > decimales) {
            return invalido(campo, mensaje);
        }
        // Ya cabe: 1000.0 y 1E3 pasan a 1000 para que POST y GET respondan lo mismo (C-11).
        return sinCeros.setScale(decimales, RoundingMode.UNNECESSARY);
    }

    private JsonNode obligatorio(String campo) {
        return cuerpo.hasNonNull(campo) ? cuerpo.get(campo) : invalido(campo, "Es obligatorio.");
    }

    /** Anota el error y devuelve null para seguir revisando los demás campos. */
    private <T> T invalido(String campo, String mensaje) {
        errores.add(new ErrorCampo(campo, mensaje));
        return null;
    }
}
