package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraFechaValoracionTest {

    private static final LocalDate FESTIVO = LocalDate.parse("2026-05-01");

    private final CalculadoraFechaValoracion calculadora =
            new CalculadoraFechaValoracion(new CalendarioFestivos(Set.of(FESTIVO)));

    @ParameterizedTest(name = "{0}")
    @CsvSource(textBlock = """
            dia 25 valora el mismo dia,               2026-05-25, 2026-05-25
            festivo antes del corte no se mueve,      2026-05-01, 2026-05-01
            fin de semana antes del corte no mueve,   2026-05-02, 2026-05-02
            dia 26 pasa al siguiente habil,           2026-05-26, 2026-05-27
            salta festivo y fin de semana,            2026-04-30, 2026-05-04
            """)
    void calculaLaFechaDeValoracion(String escenario, LocalDate radicacion, LocalDate esperada) {
        LocalDate valoracion = calculadora.calcular(radicacion);

        assertThat(valoracion).isEqualTo(esperada);
    }

    @Test
    void fueraDeCoberturaFallaDeFormaExplicita() {
        LocalDate radicacion = LocalDate.parse("2028-03-27");

        assertThatThrownBy(() -> calculadora.calcular(radicacion))
                .isInstanceOf(CalendarioSinCoberturaException.class);
    }

    @Test
    void unCalendarioVacioNoSePermite() {
        assertThatThrownBy(() -> new CalendarioFestivos(Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
