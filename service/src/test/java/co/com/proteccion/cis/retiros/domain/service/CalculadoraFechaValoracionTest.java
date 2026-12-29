package co.com.proteccion.cis.retiros.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosLegado;

class CalculadoraFechaValoracionTest {

    private final CalculadoraFechaValoracion calculadora =
            new CalculadoraFechaValoracion(new CalendarioFestivosLegado());

    @ParameterizedTest(name = "{0}")
    @CsvSource({"2025-06-25", "2025-02-08", "2024-12-25", "2025-06-01"})
    @DisplayName("RN-09: hasta el día 25 se valora el mismo día, aunque no sea hábil")
    void hastaElCorte(LocalDate radicacion) {
        assertThat(calculadora.calcular(radicacion)).isEqualTo(radicacion);
    }

    @ParameterizedTest(name = "{0} se valora el {1}")
    @CsvSource({
        "2025-08-26, 2025-08-27",
        "2025-08-28, 2025-08-29",
        "2025-11-28, 2025-12-01",
        "2025-11-29, 2025-12-01",
        "2024-03-27, 2024-04-01",
        "2024-04-30, 2024-05-02"
    })
    @DisplayName("RN-10: desde el día 26 se valora el siguiente día hábil")
    void despuesDelCorte(LocalDate radicacion, LocalDate valoracion) {
        assertThat(calculadora.calcular(radicacion)).isEqualTo(valoracion);
    }

    @Tag("mejora-M2")
    @ParameterizedTest(name = "{0} se valora el {1}")
    @CsvSource({"2026-04-30, 2026-05-01", "2025-12-31, 2026-01-01", "2025-06-27, 2025-06-30"})
    @DisplayName("RN-10, MEJORA M2: los festivos desde 2025 no están en la tabla del legado")
    void festivosFueraDeLaTabla(LocalDate radicacion, LocalDate valoracion) {
        assertThat(calculadora.calcular(radicacion)).isEqualTo(valoracion);
    }

    @ParameterizedTest(name = "{0} se valora el {1}")
    @CsvSource({"1999-12-31, 2000-01-01", "1999-11-27, 1999-11-29"})
    @DisplayName("RN-10: antes del 2000-01-02 el legado omite domingos, pero no sábados")
    void antesDeLaReferencia(LocalDate radicacion, LocalDate valoracion) {
        assertThat(calculadora.calcular(radicacion)).isEqualTo(valoracion);
    }
}
