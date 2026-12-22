package co.com.proteccion.cis.retiros.infrastructure.calendario;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarioColombiaTest {

    private static final Path PROGRAMA = Path.of("..", "legacy", "RETCES01.rpgle");
    private static final Path REFERENCIA = Path.of("..", "docs", "festivos-colombia-2025-2027.csv");

    private final CalendarioColombia calendario = new CalendarioColombia();

    @Test
    @DisplayName("RN-15: contiene exactamente los festivos del programa y los del calendario de referencia")
    void coincideConLasDosFuentes() throws IOException {
        Stream<String> programa = Files.readAllLines(PROGRAMA).stream()
                .dropWhile(linea -> !linea.startsWith("**CTDATA FES")).skip(1);
        Stream<String> referencia = Files.readAllLines(REFERENCIA).stream().skip(1).map(linea -> linea.split(",")[0]);
        List<LocalDate> esperados = Stream.concat(programa, referencia)
                .filter(linea -> !linea.isBlank()).map(linea -> LocalDate.parse(linea.trim())).toList();

        List<LocalDate> festivos = LocalDate.of(2000, 1, 1).datesUntil(LocalDate.of(2100, 1, 1))
                .filter(calendario::esFestivo).toList();

        assertThat(festivos).containsExactlyInAnyOrderElementsOf(esperados);
    }
}
