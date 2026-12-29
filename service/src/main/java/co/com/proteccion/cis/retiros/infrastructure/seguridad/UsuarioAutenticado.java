package co.com.proteccion.cis.retiros.infrastructure.seguridad;

import java.util.Arrays;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import co.com.proteccion.cis.retiros.application.seguridad.AccesoDenegadoException;
import co.com.proteccion.cis.retiros.application.seguridad.Perfil;
import co.com.proteccion.cis.retiros.application.seguridad.Usuario;

/** Traduce la autenticación de Spring al usuario de la aplicación (SEG-02 y SEG-06). */
public final class UsuarioAutenticado {

    private static final String PREFIJO = "ROLE_";

    private UsuarioAutenticado() {
    }

    /** Exige exactamente un perfil conocido. */
    public static Usuario desde(Authentication autenticacion) {
        List<String> roles = autenticacion.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        List<Perfil> perfiles = Arrays.stream(Perfil.values())
                .filter(perfil -> roles.contains(PREFIJO + perfil.name()))
                .toList();
        if (perfiles.size() != 1) {
            throw new AccesoDenegadoException();
        }
        return new Usuario(autenticacion.getName(), perfiles.get(0));
    }
}
