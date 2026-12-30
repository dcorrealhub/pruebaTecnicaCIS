package co.com.proteccion.cis.retiros.domain.model;

public enum CodigoResultado {
    A00, A01, R04, R01, R03, R02, R99;

    public boolean esAprobacion() {
        return this == A00 || this == A01;
    }
}
