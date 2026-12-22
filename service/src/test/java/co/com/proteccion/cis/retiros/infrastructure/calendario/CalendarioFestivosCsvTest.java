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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalendarioFestivosCsvTest {

    private static final Path PROGRAMA_LEGADO = Path.of("..", "legacy", "RETCES01.rpgle");
    private static final String INICIO_TABLA = "**CTDATA FES";
    private static final int FESTIVOS_LEGADO = 36;

    @Test
    @DisplayName("Tiene exactamente los festivos escritos en el programa RPG")
    void coincideConLaTablaDelLegado() throws IOException {
        var calendario = new CalendarioFestivosCsv(CalendarioFestivosCsv.TABLA_LEGADO);
        List<LocalDate> tabla = leerTablaDelPrograma();

        List<LocalDate> reconocidos = LocalDate.parse("2022-01-01")
                .datesUntil(LocalDate.parse("2028-01-01")).filter(calendario::esFestivo).toList();

        assertThat(tabla).hasSize(FESTIVOS_LEGADO);
        assertThat(reconocidos).containsExactlyElementsOf(tabla);
    }

    @Test
    @DisplayName("Falla al arrancar si el calendario no existe")
    void fallaSiNoExiste() {
        assertThatThrownBy(() -> new CalendarioFestivosCsv("/calendario/inexistente.csv"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static List<LocalDate> leerTablaDelPrograma() throws IOException {
        try (Stream<String> lineas = Files.lines(PROGRAMA_LEGADO)) {
            return lineas.map(String::trim).dropWhile(linea -> !linea.equals(INICIO_TABLA))
                    .skip(1).filter(linea -> !linea.isBlank()).map(LocalDate::parse).toList();
        }
    }
}
