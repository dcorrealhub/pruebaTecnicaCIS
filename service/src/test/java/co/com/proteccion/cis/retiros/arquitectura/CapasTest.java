package co.com.proteccion.cis.retiros.arquitectura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Protege las dependencias entre capas de CLAUDE.md sin agregar librerías. */
class CapasTest {

    private static final String BASE = "co.com.proteccion.cis.retiros";
    private static final Path FUENTES = Path.of("src", "main", "java").resolve(BASE.replace('.', '/'));

    @ParameterizedTest(name = "{0} solo depende de {1}")
    @CsvSource(delimiter = ';', value = {
            "domain; java\\.(?!sql)|co.com.proteccion.cis.retiros\\.domain\\.",
            "application; java\\.(?!sql)|org\\.springframework\\.(stereotype|transaction)\\.|co.com.proteccion.cis.retiros\\.domain\\."})
    @DisplayName("Clean Architecture: las dependencias apuntan hacia adentro")
    void respetaLasDependencias(String capa, String permitidos) throws IOException {
        assertThat(importaciones(capa)).isNotEmpty().allMatch(linea -> linea.matches("import (static )?(" + permitidos + ").*"));
    }

    @Test
    @DisplayName("CQRS: una consulta no puede usar el puerto de escritura")
    void laConsultaNoEscribe() throws IOException {
        assertThat(importaciones("application/query")).isNotEmpty()
                .noneMatch(linea -> linea.contains("RegistroSimulaciones"));
    }

    @Test
    @DisplayName("Clean Architecture: la capa web usa los handlers, no la persistencia ni los puertos")
    void laWebNoUsaRepositorios() throws IOException {
        assertThat(importaciones("infrastructure/web")).isNotEmpty()
                .noneMatch(linea -> linea.matches(".*(infrastructure\\.persistence|domain\\.port|java\\.sql|springframework\\.jdbc).*"));
    }

    private static List<String> importaciones(String capa) throws IOException {
        try (Stream<Path> archivos = Files.walk(FUENTES.resolve(capa))) {
            return archivos.filter(archivo -> archivo.toString().endsWith(".java"))
                    .flatMap(CapasTest::lineas).filter(linea -> linea.startsWith("import ")).toList();
        }
    }

    private static Stream<String> lineas(Path archivo) {
        try {
            return Files.readAllLines(archivo).stream();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
