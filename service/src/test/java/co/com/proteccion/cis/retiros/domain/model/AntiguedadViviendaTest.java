package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AntiguedadViviendaTest {

    @ParameterizedTest(name = "afiliado {0}, radica {1}: {2}")
    @DisplayName("RN-06: exige 12 meses calendario y no mira el día (B5, B6, B16)")
    @CsvSource({
            "2025-03-31, 2026-03-01, true",
            "2025-03-01, 2026-03-31, true",
            "2025-04-01, 2026-03-31, false",
            "2025-02-28, 2026-03-01, true",
            "2025-12-01, 2026-11-30, false",
            "2025-12-31, 2026-12-01, true",
            "2026-03-10, 2026-03-10, false",
            "2027-06-01, 2026-03-10, false"})
    void docePorMesCalendario(LocalDate afiliacion, LocalDate radicacion, boolean cumple) {
        assertThat(AntiguedadVivienda.cumple(afiliacion, radicacion)).isEqualTo(cumple);
    }
}
