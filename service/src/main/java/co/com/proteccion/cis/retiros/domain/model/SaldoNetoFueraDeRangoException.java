package co.com.proteccion.cis.retiros.domain.model;

/** C-3: el saldo menos los embargos no cabe en el campo de trabajo del RPG. */
public class SaldoNetoFueraDeRangoException extends RuntimeException {

    public SaldoNetoFueraDeRangoException() {
        super("El saldo menos los embargos supera los 13 dígitos enteros.");
    }
}
