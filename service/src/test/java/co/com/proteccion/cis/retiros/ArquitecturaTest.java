package co.com.proteccion.cis.retiros;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Impide que una capa interna dependa de un framework o de una capa externa. */
@DisplayName("Reglas de arquitectura")
class ArquitecturaTest {

    private static final String BASE = "co.com.proteccion.cis.retiros.";
    private static final Path FUENTES = Path.of("src/main/java", BASE.replace('.', '/'));
    /** Nombres calificados en cualquier parte del código, no solo en los import. */
    private static final Pattern REFERENCIA = Pattern.compile("\\b(?:java|javax|jakarta|org|com|co|net|io)(?:\\.\\w+)+");

    @ParameterizedTest(name = "{0} solo depende de {1}")
    @CsvSource({
        "domain/model, domain.model",
        "domain/port, domain.model|domain.port",
        "domain/service, domain",
        "application/command, domain|application.command",
        "application/query, domain|application.query"
    })
    @DisplayName("El dominio y la aplicación no conocen frameworks ni capas externas")
    void dependencias(String carpeta, String permitidos) throws IOException {
        List<String> prefijos = List.of(permitidos.split("\\|"));
        List<Path> archivos;
        try (var rutas = Files.walk(FUENTES.resolve(carpeta))) {
            archivos = rutas.filter(ruta -> ruta.toString().endsWith(".java")).toList();
        }
        assertThat(archivos).hasSizeGreaterThan(1);

        for (Path archivo : archivos) {
            assertThat(REFERENCIA.matcher(Files.readString(archivo)).results().map(r -> r.group()))
                    .as(archivo.toString())
                    .allMatch(nombre -> nombre.startsWith("java.") && !nombre.startsWith("java.sql")
                            || prefijos.stream().anyMatch(p -> nombre.startsWith(BASE + p)));
        }
    }
}
