package co.com.proteccion.cis.retiros.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.soporte.CasoDorado;
import co.com.proteccion.cis.retiros.soporte.FuentesDelReto;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

/** Las políticas se eligen por variable de entorno y un valor desconocido impide arrancar (spec, sección 7). */
class ReglasConfigTest {

    /** Carga application.yml y simula una variable de entorno del sistema. */
    private static ApplicationContextRunner conVariable(String nombre, String valor) {
        return new ApplicationContextRunner()
                .withInitializer(contexto -> contexto.getEnvironment().getPropertySources().addFirst(
                        new SystemEnvironmentPropertySource(
                                "prueba-" + StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                                Map.of(nombre, valor))))
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(ReglasConfig.class);
    }

    @Test
    void porDefectoUsaLasPoliticasAprobadas() {
        conVariable("OTRA", "x").run(contexto ->
                assertThat(contexto.getBean(PoliticasRetiro.class)).isEqualTo(PoliticasRetiro.aprobadas()));
    }

    @ParameterizedTest(name = "{0}={1}: {2} da {3} por {4}")
    @CsvSource({
        "RETIROS_REGLAS_EMBARGOS, LEGADO, C034, A00, 2612000, 2025-08-08",
        "RETIROS_REGLAS_FESTIVOS, LEGADO, C024, A01, 7755000, 2026-05-01",
        "RETIROS_REGLAS_REDONDEO, PESO_CERCANO, C001, A01, 98798322, 2025-09-24",
        "RETIROS_REGLAS_ANTIGUEDAD, FECHA_EXACTA, C014, R02, 0, ''"
    })
    void cadaVariableDeEntornoCambiaSuPolitica(String variable, String valor, String id, String codigo, String monto,
            String fecha) {
        CasoDorado caso = FuentesDelReto.casosDorados().stream().filter(c -> c.id().equals(id)).findFirst()
                .orElseThrow();
        conVariable(variable, valor).run(contexto -> assertThat(CasoDorado.Salida.de(
                contexto.getBean(SimuladorRetiro.class).simular(caso.solicitud())))
                .isEqualTo(CasoDorado.Salida.de(codigo, monto, fecha)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"embargos", "festivos", "redondeo", "antiguedad"})
    void unValorDesconocidoOVacioImpideArrancar(String propiedad) {
        for (String valor : new String[] {"NO_EXISTE", ""}) {
            conVariable("RETIROS_REGLAS_" + propiedad.toUpperCase(), valor).run(contexto -> {
                assertThat(contexto).hasFailed();
                assertThat(contexto.getStartupFailure()).hasStackTraceContaining(propiedad);
            });
        }
    }
}
