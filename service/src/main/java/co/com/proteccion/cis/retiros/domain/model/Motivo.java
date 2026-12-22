package co.com.proteccion.cis.retiros.domain.model;

import java.util.Arrays;
import java.util.Optional;

/** Motivos de retiro activos (RN-03). {@code CA} está en evaluación y por eso no figura. */
public enum Motivo {
    VI,
    ED;

    /** Comparación exacta: sensible a mayúsculas y sin recortar espacios, como el legado. */
    public static Optional<Motivo> desde(String codigo) {
        return Arrays.stream(values()).filter(motivo -> motivo.name().equals(codigo)).findFirst();
    }
}
