package co.com.proteccion.cis.retiros.infrastructure.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.TestingAuthenticationToken;

import co.com.proteccion.cis.retiros.application.seguridad.AccesoDenegadoException;
import co.com.proteccion.cis.retiros.application.seguridad.Perfil;
import co.com.proteccion.cis.retiros.application.seguridad.Usuario;

class UsuarioAutenticadoTest {

    @Test
    @DisplayName("SEG-02: toma nombre y perfil de la autenticación")
    void usuarioConPerfil() {
        assertThat(UsuarioAutenticado.desde(new TestingAuthenticationToken("ana", null, "ROLE_ASESOR")))
                .isEqualTo(new Usuario("ana", Perfil.ASESOR));
    }

    @ParameterizedTest(name = "roles: {0}")
    @ValueSource(strings = {"", "ROLE_OTRO", "ASESOR", "ROLE_AFILIADO,ROLE_ASESOR"})
    @DisplayName("SEG-06: sin un único perfil conocido no hay acceso")
    void sinPerfilUnico(String roles) {
        var autenticacion = new TestingAuthenticationToken(
                "ana", null, roles.isEmpty() ? new String[0] : roles.split(","));

        assertThatExceptionOfType(AccesoDenegadoException.class)
                .isThrownBy(() -> UsuarioAutenticado.desde(autenticacion));
    }
}
