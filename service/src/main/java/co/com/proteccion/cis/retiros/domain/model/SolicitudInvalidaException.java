package co.com.proteccion.cis.retiros.domain.model;

/** Un dato de la solicitud no cabe en los límites del modelo. No incluye el valor recibido. */
public class SolicitudInvalidaException extends IllegalArgumentException {

    private final String campo;

    public SolicitudInvalidaException(String campo) {
        super("Valor no válido para " + campo);
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
