package co.com.proteccion.cis.retiros.infrastructure.calendario;

import co.com.proteccion.cis.retiros.domain.port.CalendarioNoDisponibleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("RN-08: calendario de festivos (D2)")
class CalendarioFestivosCsvTest {

    private static final String ARCHIVO = "festivos-colombia-2025-2027.csv";

    private final CalendarioFestivosCsv calendario = new CalendarioFestivosCsv("/" + ARCHIVO);

    @Test
    void reconoceFestivosYDiasOrdinarios() {
        assertThat(calendario.esFestivo(LocalDate.of(2025, 1, 1))).isTrue();
        assertThat(calendario.esFestivo(LocalDate.of(2027, 12, 25))).isTrue();
        assertThat(calendario.esFestivo(LocalDate.of(2026, 5, 4))).isFalse();
    }

    @Test
    void fallaFueraDeLaVigencia() {
        assertThatThrownBy(() -> calendario.esFestivo(LocalDate.of(2024, 12, 27)))
                .isInstanceOf(CalendarioNoDisponibleException.class);
        assertThatThrownBy(() -> calendario.esFestivo(LocalDate.of(2028, 1, 3)))
                .isInstanceOf(CalendarioNoDisponibleException.class);
    }

    @Test
    @DisplayName("El recurso empaquetado es igual al calendario de docs/")
    void coincideConLaFuente() throws IOException {
        assertThat(Files.readAllLines(Path.of("src/main/resources", ARCHIVO)))
                .isEqualTo(Files.readAllLines(Path.of("../docs", ARCHIVO)));
    }
}
