package co.com.proteccion.cis.retiros.infrastructure.config;

import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosLegado;

@Configuration
class CasosDeUsoConfig {

    @Bean
    CalendarioFestivos calendarioFestivos() {
        return new CalendarioFestivosLegado();
    }

    @Bean
    SimuladorRetiro simuladorRetiro(CalendarioFestivos calendario) {
        return SimuladorRetiro.conReglasDelLegado(calendario);
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro) {
        return new SimularRetiroHandler(simulador, registro, UUID::randomUUID);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones consultas) {
        return new ConsultarSimulacionHandler(consultas);
    }
}
