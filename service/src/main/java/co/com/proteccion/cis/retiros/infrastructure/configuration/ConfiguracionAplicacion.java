package co.com.proteccion.cis.retiros.infrastructure.configuration;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.port.SimulacionCommandPort;
import co.com.proteccion.cis.retiros.domain.port.SimulacionQueryPort;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ConfiguracionAplicacion {
    @Bean
    SimuladorRetiro simuladorRetiro() {
        return new SimuladorRetiro();
    }

    @Bean
    Clock relojAplicacion() {
        return Clock.systemUTC();
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(
            SimuladorRetiro simulador,
            SimulacionCommandPort repositorio,
            Clock reloj) {
        return new SimularRetiroHandler(simulador, repositorio, reloj);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(SimulacionQueryPort repositorio) {
        return new ConsultarSimulacionHandler(repositorio);
    }
}
