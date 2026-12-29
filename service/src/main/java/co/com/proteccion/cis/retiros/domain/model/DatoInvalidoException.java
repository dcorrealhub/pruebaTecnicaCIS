package co.com.proteccion.cis.retiros.domain.model;

/** El dato no se puede representar en los campos del legado. No es un rechazo de negocio. */
public class DatoInvalidoException extends RuntimeException {

    private final String campo;

    public DatoInvalidoException(String campo, String motivo) {
        super(campo + ": " + motivo);
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
