package co.com.proteccion.cis.retiros.domain.model;

/**
 * Códigos de resultado heredados de RETCES01.
 */
public enum CodigoResultado {

    /** Aprobado por el valor solicitado. */
    A00,
    /** Aprobado por un valor menor al solicitado. */
    A01,
    /** Motivo no válido. */
    R01,
    /** No cumple la antigüedad. */
    R02,
    /** Sin saldo disponible. */
    R03,
    /** Monto inválido. */
    R04,
    /** Solicitud no existe. Solo aplica a la consulta, nunca a una simulación. */
    R99
}
