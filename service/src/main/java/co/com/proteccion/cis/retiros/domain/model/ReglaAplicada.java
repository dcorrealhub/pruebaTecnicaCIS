package co.com.proteccion.cis.retiros.domain.model;

import java.util.Objects;

/**
 * Un paso de la explicación del resultado.
 *
 * @param regla     ID de la spec, por ejemplo {@code RN-03}
 * @param resultado qué pasó con la regla
 * @param politica  política con la que se evaluó, o {@code null} si la regla no depende de una
 * @param detalle   motivo en lenguaje de negocio
 */
public record ReglaAplicada(String regla, ResultadoRegla resultado, String politica, String detalle) {

    public ReglaAplicada {
        Objects.requireNonNull(regla, "regla");
        Objects.requireNonNull(resultado, "resultado");
        Objects.requireNonNull(detalle, "detalle");
    }

    public static ReglaAplicada validacion(String regla, boolean cumple, Enum<?> politica, String detalle) {
        return new ReglaAplicada(regla, cumple ? ResultadoRegla.CUMPLE : ResultadoRegla.NO_CUMPLE,
                nombre(politica), detalle);
    }

    public static ReglaAplicada calculo(String regla, Enum<?> politica, String detalle) {
        return new ReglaAplicada(regla, ResultadoRegla.APLICADA, nombre(politica), detalle);
    }

    private static String nombre(Enum<?> politica) {
        return politica == null ? null : politica.name();
    }
}
