package co.com.proteccion.cis.retiros.domain.model;

import java.util.Arrays;
import java.util.Optional;

/** Motivos activos. Calamidad (CA) no está activa en el RPG. */
public enum Motivo {
    /** Vivienda. */
    VI,
    /** Educación. */
    ED;

    /** RN-04: comparación exacta, distingue mayúsculas. Vacío si el motivo no es válido. */
    public static Optional<Motivo> desde(String texto) {
        return Arrays.stream(values()).filter(motivo -> motivo.name().equals(texto)).findFirst();
    }
}
