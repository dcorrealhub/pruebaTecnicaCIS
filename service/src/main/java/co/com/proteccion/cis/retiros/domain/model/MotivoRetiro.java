package co.com.proteccion.cis.retiros.domain.model;

import java.util.Arrays;
import java.util.Optional;

/** Motivos de retiro activos (RN-02). CA (calamidad) existe en el legado pero no está activo: C-05. */
public enum MotivoRetiro {
    VIVIENDA("VI"),
    EDUCACION("ED");

    private final String codigo;

    MotivoRetiro(String codigo) {
        this.codigo = codigo;
    }

    public String codigo() {
        return codigo;
    }

    /** Comparación exacta, como el legado: "vi" o "VI " no son válidos (CB-11). */
    public static Optional<MotivoRetiro> desdeCodigo(String codigo) {
        return Arrays.stream(values()).filter(m -> m.codigo.equals(codigo)).findFirst();
    }
}
