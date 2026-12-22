package co.com.proteccion.cis.retiros.infrastructure;

import static co.com.proteccion.cis.retiros.infrastructure.persistence.CargadorFestivos.CALENDARIO_VIGENTE;
import static co.com.proteccion.cis.retiros.infrastructure.persistence.CargadorFestivos.TABLA_DEL_PROGRAMA;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.CalculadoraFechaValoracion;
import co.com.proteccion.cis.retiros.domain.model.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.model.SaldoNetoSinEmbargo;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiroParcial;
import co.com.proteccion.cis.retiros.domain.port.Calendario;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.PoliticaSaldoNeto;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CargadorFestivos;
import co.com.proteccion.cis.retiros.infrastructure.persistence.RepositorioSimulacionesJdbc;

/**
 * Cableado del servicio. Solo existe el comportamiento objetivo: no hay propiedad ni perfil que active el
 * modo legado.
 */
@Configuration
public class ConfiguracionSimulacion {

    @Bean
    Calendario calendario() {
        Set<LocalDate> festivos = Stream
                .concat(CargadorFestivos.cargar(TABLA_DEL_PROGRAMA).stream(),
                        CargadorFestivos.cargar(CALENDARIO_VIGENTE).stream())
                .collect(Collectors.toUnmodifiableSet());
        return new CalendarioFestivos(festivos);
    }

    @Bean
    PoliticaSaldoNeto politicaSaldoNeto() {
        return new SaldoNetoSinEmbargo();
    }

    @Bean
    SimuladorRetiroParcial simuladorRetiroParcial(PoliticaSaldoNeto politica, Calendario calendario) {
        return new SimuladorRetiroParcial(politica, new CalculadoraFechaValoracion(calendario));
    }

    @Bean
    RepositorioSimulacionesJdbc repositorioSimulaciones(JdbcClient jdbc) {
        return new RepositorioSimulacionesJdbc(jdbc);
    }

    @Bean
    SimularRetiroHandler simularRetiroHandler(SimuladorRetiroParcial simulador, RegistroSimulaciones registro) {
        return new SimularRetiroHandler(simulador, registro);
    }

    @Bean
    ConsultarSimulacionHandler consultarSimulacionHandler(ConsultaSimulaciones consulta) {
        return new ConsultarSimulacionHandler(consulta);
    }
}
