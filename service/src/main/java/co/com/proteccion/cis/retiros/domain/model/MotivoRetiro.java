package co.com.proteccion.cis.retiros.domain.model;

import java.util.Arrays;
import java.util.Optional;

/** Motivos activos. Calamidad (CA) no está activa en el legado y se rechaza como cualquier otro (CT-06). */
public enum MotivoRetiro {
    VI,
    ED;

    /** RN-03: la comparación es exacta, distingue mayúsculas de minúsculas. */
    public static Optional<MotivoRetiro> desde(String codigo) {
        return Arrays.stream(values()).filter(motivo -> motivo.name().equals(codigo)).findFirst();
    }
}
