package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Arma el simulador con las políticas configuradas y las deja registradas en el log de inicio. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ReglasProperties.class)
public class ReglasConfig {

    private static final Logger LOG = LoggerFactory.getLogger(ReglasConfig.class);

    @Bean
    PoliticasRetiro politicasRetiro(ReglasProperties reglas) {
        LOG.info("Políticas activas: embargos={}, festivos={}, redondeo={}, antiguedad={}",
                reglas.embargos(), reglas.festivos(), reglas.redondeo(), reglas.antiguedad());
        return new PoliticasRetiro(reglas.embargos(), reglas.festivos(), reglas.redondeo(), reglas.antiguedad());
    }

    @Bean
    CalendarioFestivos calendarioFestivos() {
        return new CalendarioFestivosCsv();
    }

    @Bean
    SimuladorRetiro simuladorRetiro(PoliticasRetiro politicas, CalendarioFestivos calendario) {
        return new SimuladorRetiro(politicas, calendario);
    }
}
