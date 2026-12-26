package co.com.proteccion.cis.retiros.infrastructure.config;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/**
 * Detiene el arranque si falta una credencial. Sin esto, Spring enviaría a la base de datos
 * el texto literal "${DB_PASSWORD}". El perfil test usa H2 y no necesita estas variables.
 */
@Configuration(proxyBeanMethods = false)
@Profile("!test")
public class ComprobacionCredenciales {

    /** Un BeanFactoryPostProcessor corre antes de crear los demás objetos, incluida la conexión. */
    @Bean
    static BeanFactoryPostProcessor comprobarCredenciales(Environment entorno) {
        return fabrica -> comprobar(entorno);
    }

    /** El mensaje nombra las variables, nunca sus valores. */
    static void comprobar(Environment entorno) {
        List<String> faltantes = Stream.of("DB_USER", "DB_PASSWORD")
                .filter(variable -> !StringUtils.hasText(entorno.getProperty(variable)))
                .toList();
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException(
                    "Faltan variables de entorno obligatorias o están vacías: " + String.join(", ", faltantes));
        }
    }
}
