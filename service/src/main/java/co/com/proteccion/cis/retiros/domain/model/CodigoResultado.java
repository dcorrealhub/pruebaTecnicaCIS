package co.com.proteccion.cis.retiros.domain.model;

/** Códigos de resultado del programa legado RETCES01. */
public enum CodigoResultado {
    /** Aprobado por el valor solicitado. */
    A00,
    /** Aprobado por un valor menor al solicitado. */
    A01,
    /** Motivo no válido. */
    R01,
    /** No cumple la antigüedad mínima. */
    R02,
    /** Sin saldo disponible después de embargos. */
    R03,
    /** Monto solicitado inválido. */
    R04,
    /** La simulación consultada no existe. */
    R99;

    public boolean esAprobacion() {
        return this == A00 || this == A01;
    }
}
