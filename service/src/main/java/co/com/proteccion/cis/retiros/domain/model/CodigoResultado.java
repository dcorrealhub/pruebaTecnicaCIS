package co.com.proteccion.cis.retiros.domain.model;

/** Códigos de resultado del programa legado RETCES01. */
public enum CodigoResultado {
    A00("Aprobado por el valor solicitado"),
    A01("Aprobado por un valor menor al solicitado"),
    R01("Motivo no válido"),
    R02("No cumple antigüedad"),
    R03("Sin saldo disponible"),
    R04("Monto solicitado inválido"),
    R99("La solicitud no existe");

    private final String descripcion;

    CodigoResultado(String descripcion) {
        this.descripcion = descripcion;
    }

    public String descripcion() {
        return descripcion;
    }

    public boolean esAprobado() {
        return this == A00 || this == A01;
    }
}
