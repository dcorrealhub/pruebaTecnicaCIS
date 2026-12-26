package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.Fuentes;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FechaValoracionTest {

    private final Calendario calendario = Fuentes.calendario();

    @ParameterizedTest(name = "radicada {0}, valorada {1}")
    @DisplayName("RN-10: hasta el día 25 se valora el mismo día, sin mirar el calendario (B10, B12)")
    @CsvSource({
            "2025-11-25, 2025-11-25",
            "2026-01-01, 2026-01-01",
            "2026-03-07, 2026-03-07",
            "2030-03-10, 2030-03-10"})
    void mismoDia(LocalDate radicacion, LocalDate valoracion) {
        assertThat(FechaValoracion.para(radicacion, calendario)).isEqualTo(valoracion);
    }

    @ParameterizedTest(name = "radicada {0}, valorada {1}")
    @DisplayName("RN-10 y RN-11: después del 25, el primer día hábil posterior (B11, B13, B14)")
    @CsvSource({
            "2025-11-26, 2025-11-27",
            "2025-11-28, 2025-12-01",
            "2024-03-27, 2024-04-01",
            "2025-06-27, 2025-07-01",
            "2025-12-31, 2026-01-02",
            "2022-12-31, 2023-01-02",
            "2027-12-30, 2027-12-31"})
    void siguienteDiaHabil(LocalDate radicacion, LocalDate valoracion) {
        assertThat(FechaValoracion.para(radicacion, calendario)).isEqualTo(valoracion);
    }

    @ParameterizedTest(name = "radicada {0}: falta el calendario de {1}")
    @DisplayName("RN-11: sin calendario del año falla, aunque la fecha candidata sea fin de semana (B15)")
    @CsvSource({
            "2027-12-31, 2028",
            "2022-12-30, 2022"})
    void sinCalendario(LocalDate radicacion, int anio) {
        assertThatThrownBy(() -> FechaValoracion.para(radicacion, calendario))
                .isInstanceOfSatisfying(CalendarioNoDisponible.class, e -> assertThat(e.anio()).isEqualTo(anio));
    }

    @ParameterizedTest(name = "{0} hábil: {1}")
    @DisplayName("RN-11: no es hábil el sábado, el domingo ni el festivo")
    @CsvSource({
            "2026-05-01, false",
            "2026-05-02, false",
            "2026-05-03, false",
            "2026-05-04, true"})
    void diaHabil(LocalDate fecha, boolean habil) {
        assertThat(calendario.esHabil(fecha)).isEqualTo(habil);
    }
}
