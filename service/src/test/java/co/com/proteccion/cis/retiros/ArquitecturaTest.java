package co.com.proteccion.cis.retiros;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Las dependencias apuntan hacia el dominio, como pide CLAUDE.md. */
class ArquitecturaTest {

    private static final String BASE = "co.com.proteccion.cis.retiros.";
    private static final Pattern REFERENCIA =
            Pattern.compile("\\b(?:java|javax|jakarta|org|com|co)(?:\\.[a-z][a-z0-9]*)+\\.(?:[A-Z]\\w*|\\*)");

    @ParameterizedTest(name = "{0} solo usa java.* y {1}")
    @DisplayName("Capas internas sin framework ni dependencias hacia afuera")
    @CsvSource({
            "domain/model,         domain.model",
            "domain/port,          domain.model domain.port",
            "application/command,  domain application.command",
            "application/query,    domain application.query"})
    void dependenciasPermitidas(String capa, String permitidos) throws IOException {
        List<String> prefijos = Stream.concat(Stream.of("java."),
                Stream.of(permitidos.split(" ")).map(p -> BASE + p + ".")).toList();
        Path carpeta = Path.of("src/main/java", (BASE + "x").replace('.', '/')).resolveSibling(capa);

        try (Stream<Path> archivos = Files.walk(carpeta)) {
            List<Path> fuentes = archivos.filter(a -> a.toString().endsWith(".java")).toList();
            assertThat(fuentes).hasSizeGreaterThan(1);
            for (Path fuente : fuentes) {
                assertThat(REFERENCIA.matcher(Files.readString(fuente)).results().map(r -> r.group()))
                        .as(fuente.getFileName().toString())
                        .allMatch(clase -> prefijos.stream().anyMatch(clase::startsWith));
            }
        }
    }
}
