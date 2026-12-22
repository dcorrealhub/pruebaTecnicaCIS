package co.com.proteccion.cis.retiros.arquitectura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Dependencias permitidas por capa, según CLAUDE.md. */
class ArquitecturaTest {

    private static final String BASE = "co.com.proteccion.cis.retiros.";
    private static final Path FUENTES = Path.of("src/main/java", BASE.split("\\."));
    private static final Pattern IMPORT = Pattern.compile("^import (?:static )?([^;]+);");

    @ParameterizedTest(name = "{0}")
    @DisplayName("Cada capa solo importa lo permitido")
    @CsvSource(delimiter = '|', value = {
            "domain/model               | java.",
            "domain/port                | java. BASE.domain.",
            "application/command        | java. BASE.domain.",
            "application/query          | java. BASE.domain.",
            "infrastructure/calendario  | java. BASE.domain.",
            "infrastructure/persistence | java. org.springframework. BASE.domain.",
            "infrastructure/web         | java. org.springframework. org.slf4j. com.fasterxml. BASE.domain. BASE.application."
    })
    void dependenciasPermitidas(String capa, String permitidos) throws IOException {
        List<String> prefijos = List.of(permitidos.replace("BASE.", BASE).split(" "));

        List<String> imports = imports(FUENTES.resolve(capa));

        assertThat(imports).isNotEmpty()
                .allMatch(nombre -> prefijos.stream().anyMatch(nombre::startsWith));
    }

    private static List<String> imports(Path carpeta) throws IOException {
        try (Stream<Path> archivos = Files.walk(carpeta)) {
            return archivos.filter(archivo -> archivo.toString().endsWith(".java"))
                    .flatMap(ArquitecturaTest::lineas)
                    .map(IMPORT::matcher)
                    .filter(Matcher::find)
                    .map(hallado -> hallado.group(1))
                    .toList();
        }
    }

    private static Stream<String> lineas(Path archivo) {
        try {
            return Files.readAllLines(archivo).stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
