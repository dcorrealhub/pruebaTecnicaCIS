package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.LectorSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.CalculadorFechaValoracion;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import com.fasterxml.jackson.core.StreamReadConstraints;
import java.time.Clock;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Conecta el dominio y la aplicación, que no conocen Spring, con sus adaptadores. */
@Configuration
public class ConfiguracionRetiros {

    /** Una solicitud válida ocupa menos de 1 KB: se corta antes de cargar en memoria un cuerpo abusivo. */
    @Bean
    Jackson2ObjectMapperBuilderCustomizer limitesJson() {
        var limites = StreamReadConstraints.builder().maxStringLength(1_000).maxDocumentLength(10_000L).build();
        return builder -> builder.postConfigurer(json -> json.getFactory().setStreamReadConstraints(limites));
    }

    @Bean
    CalendarioFestivos calendarioFestivos() {
        return new CalendarioFestivosCsv();
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(CalendarioFestivos festivos, RepositorioSimulaciones repositorio) {
        var simulador = new SimuladorRetiro(new CalculadorFechaValoracion(festivos));
        return new SimularRetiroHandler(simulador, repositorio, Clock.systemUTC());
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(LectorSimulaciones lector) {
        return new ConsultarSimulacionHandler(lector);
    }
}
