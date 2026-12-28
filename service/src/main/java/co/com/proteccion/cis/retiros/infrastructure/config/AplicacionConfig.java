package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AplicacionConfig {

    @Bean
    Clock reloj() {
        return Clock.systemUTC();
    }

    @Bean
    SimuladorRetiro simuladorRetiro(CalendarioFestivos calendario) {
        return new SimuladorRetiro(calendario);
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro, Clock reloj) {
        return new SimularRetiroHandler(simulador, registro, reloj);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones consulta) {
        return new ConsultarSimulacionHandler(consulta);
    }
}
