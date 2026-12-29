package co.com.proteccion.cis.retiros.infrastructure.seguridad;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import co.com.proteccion.cis.retiros.application.seguridad.Perfil;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Usuarios de demostración. Un perfil desconocido o una contraseña corta impiden arrancar el servicio. */
@Validated
@ConfigurationProperties("seguridad")
record UsuariosProperties(@NotEmpty List<@Valid Cuenta> usuarios) {

    record Cuenta(
            @NotBlank @Size(max = 100) String nombre,
            @NotNull Perfil perfil,
            @NotNull @Size(min = 12, max = 72, message = "defina en su variable de entorno una contraseña de 12 a 72 caracteres")
            String contrasena) {

        @Override
        public String toString() {
            return "Cuenta[perfil=" + perfil + "]";
        }
    }
}
