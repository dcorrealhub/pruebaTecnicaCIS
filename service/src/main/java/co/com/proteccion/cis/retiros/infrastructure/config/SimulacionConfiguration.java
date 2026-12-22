package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registra las piezas de dominio y aplicación, que no conocen Spring.
 */
@Configuration
public class SimulacionConfiguration {

    @Bean
    CalendarioFestivos calendarioFestivos() {
        return new CalendarioFestivosCsv(CalendarioFestivosCsv.TABLA_LEGADO);
    }

    @Bean
    SimuladorRetiro simuladorRetiro(CalendarioFestivos calendario) {
        return new SimuladorRetiro(calendario);
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro) {
        return new SimularRetiroHandler(simulador, registro);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones consulta) {
        return new ConsultarSimulacionHandler(consulta);
    }
}
