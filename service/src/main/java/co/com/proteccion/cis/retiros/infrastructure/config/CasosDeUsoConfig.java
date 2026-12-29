package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Conecta cada caso de uso solo con el puerto que le corresponde (CQRS). */
@Configuration(proxyBeanMethods = false)
public class CasosDeUsoConfig {

    @Bean
    SimularRetiroHandler simularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro) {
        return new SimularRetiroHandler(simulador, registro, Clock.systemUTC());
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones consulta) {
        return new ConsultarSimulacionHandler(consulta);
    }
}
