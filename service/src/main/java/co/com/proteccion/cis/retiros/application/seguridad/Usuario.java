package co.com.proteccion.cis.retiros.application.seguridad;

import java.util.Objects;

/** Usuario autenticado que ejecuta el caso de uso. */
public record Usuario(String nombre, Perfil perfil) {

    public Usuario {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(perfil, "perfil");
    }

    /** Sin el nombre, para que no llegue a los logs. */
    @Override
    public String toString() {
        return "Usuario[perfil=" + perfil + "]";
    }
}
