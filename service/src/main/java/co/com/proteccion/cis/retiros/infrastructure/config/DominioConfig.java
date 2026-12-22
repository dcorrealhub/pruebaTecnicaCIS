package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Conecta el dominio con Spring desde fuera, para que el dominio no dependa del framework. */
@Configuration
class DominioConfig {

    @Bean
    SimuladorRetiro simuladorRetiro(CalendarioFestivos calendario) {
        return new SimuladorRetiro(calendario);
    }
}
