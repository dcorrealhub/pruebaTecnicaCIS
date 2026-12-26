package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.service.CalculadoraFechaValoracion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CalendarioFestivosRpgTest {

    private static final Path FUENTE_RPG = Path.of("..", "legacy", "RETCES01.rpgle");

    private final CalendarioFestivosRpg calendario = new CalendarioFestivosRpg();

    @Test
    @DisplayName("RN-14: los festivos son exactamente los 36 de la tabla FES del RPG")
    void mismosFestivosQueElRpg() throws IOException {
        List<String> lineas = Files.readAllLines(FUENTE_RPG);
        List<LocalDate> tablaRpg = lineas.subList(lineas.indexOf("**CTDATA FES") + 1, lineas.size()).stream()
                .map(String::strip)
                .filter(linea -> !linea.isEmpty())
                .map(LocalDate::parse)
                .toList();
        assertThat(tablaRpg).hasSize(36);

        // Se recorren todos los días para detectar también festivos de más, como los del CSV 2025-2027.
        List<LocalDate> festivos = LocalDate.of(2000, 1, 1).datesUntil(LocalDate.of(2051, 1, 1))
                .filter(calendario::esFestivo)
                .toList();

        assertThat(festivos).containsExactlyInAnyOrderElementsOf(tablaRpg);
    }

    @Test
    @DisplayName("RN-14: el 2024-04-30 se valora el 2024-05-02, porque el 1 de mayo está en la tabla")
    void saltaUnFestivoDeLaTabla() {
        var calculadora = new CalculadoraFechaValoracion(calendario);

        assertThat(calculadora.calcular(LocalDate.of(2024, 4, 30))).isEqualTo("2024-05-02");
    }

    @Test
    @DisplayName("RN-14: el 2026-04-30 se valora el 2026-05-01, festivo ausente de la tabla (C024, P2)")
    void noConoceFestivosPosterioresA2024() {
        var calculadora = new CalculadoraFechaValoracion(calendario);

        assertThat(calculadora.calcular(LocalDate.of(2026, 4, 30))).isEqualTo("2026-05-01");
    }
}
