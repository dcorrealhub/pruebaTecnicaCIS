package co.com.proteccion.cis.retiros.infrastructure.calendario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Calendario de festivos")
class CalendarioFestivosCsvTest {

    private final CalendarioFestivosCsv calendario = new CalendarioFestivosCsv();

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"2025-01-01, true", "2026-05-01, true", "2027-12-25, true", "2025-01-02, false", "2027-12-31, false"})
    @DisplayName("Reconoce los festivos de 2025 a 2027")
    void reconoce(LocalDate fecha, boolean esperado) {
        assertThat(calendario.esFestivo(fecha)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2024-12-31", "2028-01-01"})
    @DisplayName("Falla fuera de los años cubiertos")
    void fueraDeCobertura(LocalDate fecha) {
        assertThatExceptionOfType(CalendarioNoDisponibleException.class)
                .isThrownBy(() -> calendario.esFestivo(fecha))
                .satisfies(error -> assertThat(error.anio()).isEqualTo(fecha.getYear()));
    }

    @Test
    @DisplayName("Un calendario inexistente impide arrancar")
    void recursoInexistente() {
        assertThatIllegalStateException().isThrownBy(() -> new CalendarioFestivosCsv("/no-existe.csv"));
    }

    @Test
    @DisplayName("El calendario empaquetado es igual al de docs/")
    void igualAlDeReferencia() throws IOException {
        assertThat(Path.of("src/main/resources" + CalendarioFestivosCsv.RECURSO))
                .hasSameTextualContentAs(Path.of("../docs/festivos-colombia-2025-2027.csv"));
        assertThat(Files.readAllLines(Path.of("../docs/festivos-colombia-2025-2027.csv"))).hasSize(54);
    }
}
