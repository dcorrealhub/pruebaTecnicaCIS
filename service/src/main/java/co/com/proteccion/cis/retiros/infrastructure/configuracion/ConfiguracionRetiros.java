package co.com.proteccion.cis.retiros.infrastructure.configuracion;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.ReglaEducacion;
import co.com.proteccion.cis.retiros.domain.model.ReglaMotivo;
import co.com.proteccion.cis.retiros.domain.model.ReglaVivienda;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
class ConfiguracionRetiros {

    @Bean
    CalendarioFestivos calendarioFestivos() {
        return new CalendarioFestivosCsv("/festivos-colombia-2025-2027.csv");
    }

    /** Un motivo nuevo se activa con un bean nuevo. */
    @Bean
    ReglaMotivo reglaVivienda() {
        return new ReglaVivienda();
    }

    @Bean
    ReglaMotivo reglaEducacion() {
        return new ReglaEducacion();
    }

    @Bean
    SimuladorRetiro simuladorRetiro(List<ReglaMotivo> reglas) {
        return new SimuladorRetiro(reglas);
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(SimuladorRetiro simulador, CalendarioFestivos calendario,
                                              RegistroSimulaciones registro) {
        return new SimularRetiroHandler(simulador, calendario, registro);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones simulaciones) {
        return new ConsultarSimulacionHandler(simulaciones);
    }
}
