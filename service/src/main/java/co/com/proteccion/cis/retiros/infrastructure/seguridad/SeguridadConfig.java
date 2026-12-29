package co.com.proteccion.cis.retiros.infrastructure.seguridad;

import java.util.Arrays;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import co.com.proteccion.cis.retiros.application.seguridad.Perfil;
import co.com.proteccion.cis.retiros.application.seguridad.Permiso;

import jakarta.servlet.DispatcherType;

/** SEG-01: todo se deniega salvo lo que se declara aquí. Los permisos salen de la tabla de {@link Perfil}. */
@Configuration
@EnableConfigurationProperties(UsuariosProperties.class)
class SeguridadConfig {

    private static final String SIMULACIONES = "/api/v1/retiros-parciales/simulaciones";

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, RespuestasSeguridad respuestas) throws Exception {
        return http
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, SIMULACIONES).hasAnyRole(roles(Permiso.SIMULAR))
                        .requestMatchers(HttpMethod.GET, SIMULACIONES + "/{id}").hasAnyRole(roles(Permiso.CONSULTAR))
                        .anyRequest().denyAll())
                .httpBasic(basic -> basic.authenticationEntryPoint(respuestas))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(respuestas)
                        .accessDeniedHandler(respuestas))
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sin sesión ni cookies. La API solo acepta JSON, que un formulario de otro sitio no puede enviar.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    PasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(UsuariosProperties propiedades, PasswordEncoder codificador) {
        return new InMemoryUserDetailsManager(propiedades.usuarios().stream()
                .map(cuenta -> User.withUsername(cuenta.nombre())
                        .password(codificador.encode(cuenta.contrasena()))
                        .roles(cuenta.perfil().name())
                        .build())
                .toList());
    }

    private static String[] roles(Permiso permiso) {
        return Arrays.stream(Perfil.values())
                .filter(perfil -> perfil.permite(permiso))
                .map(Perfil::name)
                .toArray(String[]::new);
    }
}
