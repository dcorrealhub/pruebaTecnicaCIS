package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.CalculadoraFechaValoracion;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CalendarioFestivosRpg;
import co.com.proteccion.cis.retiros.infrastructure.persistence.ConsultaSimulacionesJdbc;
import co.com.proteccion.cis.retiros.infrastructure.persistence.RepositorioSimulacionesJdbc;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration
public class CasosDeUsoConfig {

    @Bean
    CalendarioFestivos calendarioFestivos() {
        return new CalendarioFestivosRpg();
    }

    @Bean
    RepositorioSimulaciones repositorioSimulaciones(JdbcClient jdbc) {
        return new RepositorioSimulacionesJdbc(jdbc);
    }

    @Bean
    ConsultaSimulaciones consultaSimulaciones(JdbcClient jdbc) {
        return new ConsultaSimulacionesJdbc(jdbc);
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(CalendarioFestivos festivos, RepositorioSimulaciones repositorio) {
        var simulador = new SimuladorRetiro(new CalculadoraFechaValoracion(festivos));
        return new SimularRetiroHandler(simulador, repositorio, UUID::randomUUID);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones consulta) {
        return new ConsultarSimulacionHandler(consulta);
    }
}
