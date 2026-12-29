package co.com.proteccion.cis.retiros.domain.model;

/** Códigos de resultado del legado (spec, sección 5). R99 no es un resultado de simulación: lo da la consulta. */
public enum CodigoResultado {
    /** Aprobado por el valor solicitado. */
    A00(false),
    /** Aprobado por un valor menor. */
    A01(false),
    /** Motivo no válido. */
    R01(true),
    /** No cumple antigüedad. */
    R02(true),
    /** Sin saldo disponible. */
    R03(true),
    /** Monto solicitado inválido. */
    R04(true);

    private final boolean rechazo;

    CodigoResultado(boolean rechazo) {
        this.rechazo = rechazo;
    }

    public boolean esRechazo() {
        return rechazo;
    }
}
