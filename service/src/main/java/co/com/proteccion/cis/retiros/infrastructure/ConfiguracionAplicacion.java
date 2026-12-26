package co.com.proteccion.cis.retiros.infrastructure;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Declara los beans del dominio y de la aplicación, que no conocen Spring. */
@Configuration
class ConfiguracionAplicacion {

    @Bean
    Clock reloj() {
        return Clock.systemUTC();
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(CalendarioFestivos calendario, RegistroSimulaciones registro,
                                              Clock reloj) {
        return new SimularRetiroHandler(new SimuladorRetiro(), calendario, registro, reloj);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones simulaciones) {
        return new ConsultarSimulacionHandler(simulaciones);
    }
}
