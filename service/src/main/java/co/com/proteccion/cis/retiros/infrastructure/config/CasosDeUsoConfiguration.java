package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroParcialCommandHandler;
import co.com.proteccion.cis.retiros.application.query.ObtenerSimulacionQueryHandler;
import co.com.proteccion.cis.retiros.domain.model.RetiroParcialSimulador;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivosPort;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepositorioPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registra como beans de Spring las clases de domain/ y application/, que a propósito no
 * tienen ninguna anotación de framework (ver CLAUDE.md, "Separación de capas"). Todo el
 * cableado con Spring vive aquí, en infrastructure/.
 */
@Configuration
public class CasosDeUsoConfiguration {

    @Bean
    public RetiroParcialSimulador retiroParcialSimulador(CalendarioFestivosPort calendarioFestivos) {
        return new RetiroParcialSimulador(calendarioFestivos);
    }

    @Bean
    public SimularRetiroParcialCommandHandler simularRetiroParcialCommandHandler(
            RetiroParcialSimulador simulador, SimulacionRepositorioPort repositorio) {
        return new SimularRetiroParcialCommandHandler(simulador, repositorio);
    }

    @Bean
    public ObtenerSimulacionQueryHandler obtenerSimulacionQueryHandler(SimulacionRepositorioPort repositorio) {
        return new ObtenerSimulacionQueryHandler(repositorio);
    }
}
