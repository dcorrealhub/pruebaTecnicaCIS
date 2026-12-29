package co.com.proteccion.cis.retiros.application.seguridad;

/** El perfil del usuario no permite la operación. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("El perfil no permite esta operación");
    }
}
