package co.com.proteccion.cis.retiros;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Reglas de arquitectura de CLAUDE.md, comprobadas sobre el código fuente. */
class ArquitecturaTest {

    private static final String BASE = "co.com.proteccion.cis.retiros.";
    private static final Path FUENTES = Path.of("src/main/java", BASE.split("\\."));

    /** Líneas de {@code paquete} que contienen el patrón, con su archivo. */
    private static List<String> lineas(String paquete, String patron) throws IOException {
        Pattern buscado = Pattern.compile(patron);
        try (Stream<Path> archivos = Files.walk(FUENTES.resolve(paquete))) {
            return archivos.filter(a -> a.toString().endsWith(".java")).flatMap(archivo -> {
                try {
                    return Files.readAllLines(archivo).stream().filter(l -> buscado.matcher(l).find())
                            .map(l -> archivo.getFileName() + ": " + l.strip());
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).toList();
        }
    }

    @Test
    void elDominioSoloDependeDeJavaYDeSiMismo() throws IOException {
        assertThat(lineas("domain", "^import (static )?(?!java\\.(math|time|util)\\.|" + Pattern.quote(BASE)
                + "domain\\.)")).isEmpty();
    }

    @Test
    void laAplicacionNoDependeDeInfraestructuraNiDeFrameworks() throws IOException {
        assertThat(lineas("application", "^import (static )?(?!java\\.|" + Pattern.quote(BASE)
                + "(domain|application)\\.)")).isEmpty();
    }

    @Test
    void nadieUsaPuntoFlotante() throws IOException {
        assertThat(lineas("", "\\b(double|float|Double|Float|doubleValue|floatValue)\\b")).isEmpty();
    }

    @Test
    void elDominioNoConsultaElReloj() throws IOException {
        assertThat(lineas("domain", "\\.now\\(|currentTimeMillis|UUID\\.randomUUID")).isEmpty();
    }

    @Test
    void comandosYConsultasNoCompartenPuertosNiHandlers() throws IOException {
        assertThat(lineas("application/command", "ConsultaSimulaciones|application\\.query")).isEmpty();
        assertThat(lineas("application/query", "RegistroSimulaciones|SimuladorRetiro|application\\.command")).isEmpty();
    }
}
