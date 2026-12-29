package co.com.proteccion.cis.retiros.infrastructure.config;

import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaAntiguedad;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaEmbargos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaFestivos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaRedondeo;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Políticas {@code retiros.reglas.*}. Un valor ausente o desconocido impide arrancar. */
@Validated
@ConfigurationProperties("retiros.reglas")
public record ReglasProperties(
        @NotNull PoliticaEmbargos embargos,
        @NotNull PoliticaFestivos festivos,
        @NotNull PoliticaRedondeo redondeo,
        @NotNull PoliticaAntiguedad antiguedad) {
}
