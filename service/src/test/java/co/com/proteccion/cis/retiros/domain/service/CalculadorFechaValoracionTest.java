package co.com.proteccion.cis.retiros.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Fecha de valoración")
class CalculadorFechaValoracionTest {

    private static final Set<LocalDate> FESTIVOS = Set.of(LocalDate.parse("2025-06-30"), LocalDate.parse("2026-01-01"),
            LocalDate.parse("2025-08-27"), LocalDate.parse("2025-08-28"), LocalDate.parse("2025-06-23"));

    private final CalculadorFechaValoracion calculador = new CalculadorFechaValoracion(fecha -> {
        if (fecha.getYear() > 2028) {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        }
        return FESTIVOS.contains(fecha);
    });

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({
        "día hábil, 2025-06-10",
        "día 1, 2025-07-01",
        "día 25, 2025-06-25",
        "día 25 en sábado, 2025-10-25",
        "domingo, 2025-06-08",
        "festivo, 2025-06-23",
        "sin calendario para el año, 2030-01-25"
    })
    @DisplayName("RN-10: hasta el día 25 no se mueve, aunque no sea hábil")
    void noSeMueve(String caso, LocalDate radicacion) {
        assertThat(calculador.calcular(radicacion)).isEqualTo(radicacion);
    }

    @ParameterizedTest(name = "{0}: {1} → {2}")
    @CsvSource({
        "día 26 seguido de hábil, 2025-06-26, 2025-06-27",
        "viernes salta el fin de semana, 2025-02-28, 2025-03-03",
        "sábado, 2025-07-26, 2025-07-28",
        "domingo, 2025-07-27, 2025-07-28",
        "fin de semana y lunes festivo, 2025-06-27, 2025-07-01",
        "festivos seguidos, 2025-08-26, 2025-08-29",
        "fin de año, 2025-12-31, 2026-01-02",
        "año bisiesto, 2028-02-28, 2028-02-29",
        "radicada en festivo, 2025-06-30, 2025-07-01"
    })
    @DisplayName("RN-09: después del 25 pasa al siguiente día hábil")
    void siguienteHabil(String caso, LocalDate radicacion, LocalDate esperada) {
        assertThat(calculador.calcular(radicacion)).isEqualTo(esperada);
    }

    @Test
    @DisplayName("CB-10: no supone que un año sin calendario carece de festivos")
    void anioSinCalendario() {
        assertThatThrownBy(() -> calculador.calcular(LocalDate.parse("2028-12-31")))
                .isInstanceOf(CalendarioNoDisponibleException.class)
                .hasMessageContaining("2029");
    }
}
