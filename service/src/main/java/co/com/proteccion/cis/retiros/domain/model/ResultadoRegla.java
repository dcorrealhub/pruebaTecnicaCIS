package co.com.proteccion.cis.retiros.domain.model;

/** Qué pasó con una regla al evaluarla. */
public enum ResultadoRegla {
    /** Validación superada. */
    CUMPLE,
    /** Validación que causó el rechazo. */
    NO_CUMPLE,
    /** Cálculo que influyó en el resultado. */
    APLICADA
}
