package co.com.proteccion.cis.retiros.domain.model;

/** Un dato de entrada no tiene sentido para el dominio. El mensaje nombra el campo y nunca su valor. */
public class EntradaInvalidaException extends RuntimeException {

    public EntradaInvalidaException(String campo) {
        super("El campo " + campo + " no puede ser negativo");
    }
}
