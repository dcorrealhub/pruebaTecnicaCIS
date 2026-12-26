package co.com.proteccion.cis.retiros.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.FechaValoracionFueraDeRangoException;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraFechaValoracionTest {

    // Festivos inventados: aquí se prueba la regla, no la tabla del RPG.
    private static final Set<LocalDate> FESTIVOS = Set.of(
            LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 27), LocalDate.of(2026, 3, 30));

    private final CalculadoraFechaValoracion calculadora = new CalculadoraFechaValoracion(FESTIVOS::contains);

    @ParameterizedTest(name = "{1}: {0}")
    @DisplayName("RN-13: hasta el día 25 se valora el mismo día, aunque no sea hábil")
    @CsvSource({
            "2026-03-25, día 25 hábil",
            "2026-07-25, día 25 sábado (C044)",
            "2026-03-01, domingo",
            "2026-03-11, festivo"
    })
    void hastaElCorte(LocalDate radicacion, String situacion) {
        assertThat(calculadora.calcular(radicacion)).isEqualTo(radicacion);
    }

    @ParameterizedTest(name = "{2}: {0} se valora el {1}")
    @DisplayName("RN-14: después del día 25 se valora el siguiente día hábil")
    @CsvSource({
            "2025-11-26, 2025-11-27, día siguiente hábil (C002)",
            "2025-11-29, 2025-12-01, salta el domingo (C069)",
            "2026-05-29, 2026-06-01, salta sábado y domingo",
            "2026-03-26, 2026-03-31, salta festivo y fin de semana y festivo"
    })
    void despuesDelCorte(LocalDate radicacion, LocalDate valoracion, String situacion) {
        assertThat(calculadora.calcular(radicacion)).isEqualTo(valoracion);
    }

    @Test
    @DisplayName("RN-14: un sábado anterior al 2000-01-02 no se reconoce; el domingo sí")
    void sabadoAnteriorAlDosMil() {
        assertThat(calculadora.calcular(LocalDate.of(1999, 11, 26))).isEqualTo(LocalDate.of(1999, 11, 27));
        assertThat(calculadora.calcular(LocalDate.of(1999, 11, 27))).isEqualTo(LocalDate.of(1999, 11, 29));
    }

    @Test
    @DisplayName("RN-14, C-8: el día siguiente al 9999-12-31 no existe en el RPG")
    void fueraDeRango() {
        assertThat(calculadora.calcular(LocalDate.of(9999, 12, 30))).isEqualTo(LocalDate.of(9999, 12, 31));
        assertThatThrownBy(() -> calculadora.calcular(LocalDate.of(9999, 12, 31)))
                .isInstanceOf(FechaValoracionFueraDeRangoException.class);
    }
}
