package co.com.proteccion.cis.retiros.domain.model;

import java.util.Optional;

/**
 * Motivos de retiro activos (RN-02). Calamidad ({@code CA}) no se migra: el legado la tiene como código sin
 * invocar, pendiente de concepto jurídico (D-07).
 */
public enum Motivo {
    /** Vivienda. */
    VI,
    /** Educación. */
    ED;

    /** Busca el motivo exacto; distingue mayúsculas, como el legado. */
    public static Optional<Motivo> desde(String codigo) {
        for (Motivo motivo : values()) {
            if (motivo.name().equals(codigo)) {
                return Optional.of(motivo);
            }
        }
        return Optional.empty();
    }
}
