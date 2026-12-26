package co.com.proteccion.cis.retiros.domain.model;

/** Códigos que puede producir una simulación. R99 no está: solo aplica a la consulta (RN-01). */
public enum CodigoResultado {
    /** Aprobado por lo solicitado. */
    A00,
    /** Aprobado por menos de lo solicitado. */
    A01,
    /** Motivo no válido. */
    R01,
    /** No cumple antigüedad. */
    R02,
    /** Sin saldo. */
    R03,
    /** Monto inválido. */
    R04
}
