package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SolicitudRetiroTest {

    @ParameterizedTest(name = "{3}: {0} a {1} = {2} meses")
    @DisplayName("RN-08: la antigüedad cuenta meses de calendario, sin mirar el día")
    @CsvSource({
            "2025-03-01, 2026-02-28, 11, un mes menos",
            "2025-03-31, 2026-03-01, 12, sin cumplir el año exacto",
            "2025-10-18, 2026-10-17, 12, C014",
            "2024-12-31, 2025-01-01, 1, cambio de año",
            "2026-05-01, 2026-03-01, -2, afiliación posterior"
    })
    void mesesDeAntiguedad(LocalDate afiliacion, LocalDate radicacion, int meses, String situacion) {
        var solicitud = new SolicitudRetiro(radicacion, "VI", afiliacion,
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE);

        assertThat(solicitud.mesesDeAntiguedad()).isEqualTo(meses);
    }
}
