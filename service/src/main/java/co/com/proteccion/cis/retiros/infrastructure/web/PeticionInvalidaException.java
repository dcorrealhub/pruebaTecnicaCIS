package co.com.proteccion.cis.retiros.infrastructure.web;

import java.util.List;

/** Petición mal formada. La lista queda vacía si el cuerpo no es un objeto JSON. */
public class PeticionInvalidaException extends RuntimeException {

    private final List<ErrorCampo> errores;

    public PeticionInvalidaException(List<ErrorCampo> errores) {
        super("Petición mal formada");
        this.errores = List.copyOf(errores);
    }

    public List<ErrorCampo> errores() {
        return errores;
    }
}
