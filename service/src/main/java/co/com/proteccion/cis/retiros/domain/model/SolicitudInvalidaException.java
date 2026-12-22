package co.com.proteccion.cis.retiros.domain.model;

/**
 * La solicitud incumple la validación estructural (spec, sección 2). No es un rechazo de negocio.
 * El mensaje nunca incluye el valor recibido.
 */
public class SolicitudInvalidaException extends RuntimeException {

    private final String campo;

    public SolicitudInvalidaException(String campo, String detalle) {
        super(campo + ": " + detalle);
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
