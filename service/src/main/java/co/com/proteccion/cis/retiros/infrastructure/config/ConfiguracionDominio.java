package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.domain.model.MotorSimulacion;
import co.com.proteccion.cis.retiros.domain.model.PoliticaSimulacion;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CalendarioFestivosLegado;
import co.com.proteccion.cis.retiros.infrastructure.persistence.JdbcCalendarioFestivos;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.ZoneId;

/** Ensambla el dominio (Java puro) con sus adaptadores. Único lugar que conoce ambos mundos. */
@Configuration
@EnableConfigurationProperties(PropiedadesParidad.class)
public class ConfiguracionDominio {

    /** Las fechas de negocio se interpretan en hora de Colombia. */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("America/Bogota"));
    }

    @Bean
    public CalendarioFestivos calendarioFestivos(PropiedadesParidad propiedades, JdbcTemplate jdbc) {
        return propiedades.festivosLegado() ? new CalendarioFestivosLegado() : new JdbcCalendarioFestivos(jdbc);
    }

    @Bean
    public MotorSimulacion motorSimulacion(PropiedadesParidad propiedades, CalendarioFestivos calendario) {
        return new MotorSimulacion(new PoliticaSimulacion(propiedades.netoAbsoluto()), calendario);
    }
}
