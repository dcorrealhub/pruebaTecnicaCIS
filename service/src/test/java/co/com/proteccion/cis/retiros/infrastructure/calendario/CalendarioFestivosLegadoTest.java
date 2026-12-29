package co.com.proteccion.cis.retiros.infrastructure.calendario;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class CalendarioFestivosLegadoTest {

    private static final Path PROGRAMA = Path.of("..", "legacy", "RETCES01.rpgle");

    @Test
    @Tag("mejora-M2")
    @DisplayName("RN-10, MEJORA M2: el calendario es idéntico a la tabla CTDATA del programa")
    void igualQueElPrograma() throws IOException {
        List<String> lineas = Files.readAllLines(PROGRAMA, StandardCharsets.UTF_8);
        List<LocalDate> tabla = lineas.subList(lineas.indexOf("**CTDATA FES") + 1, lineas.size()).stream()
                .map(String::strip)
                .filter(linea -> !linea.isEmpty())
                .map(LocalDate::parse)
                .toList();

        assertThat(tabla).hasSize(36);
        assertThat(new CalendarioFestivosLegado().festivos()).containsExactlyInAnyOrderElementsOf(tabla);
    }
}
