package co.com.proteccion.cis.retiros;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Impide que las capas internas dependan de frameworks o de infraestructura.
 */
class ArquitecturaTest {

    private static final Path RAIZ = Path.of("src/main/java/co/com/proteccion/cis/retiros");
    private static final String JAVA = "import java.";
    private static final String DOMINIO = "import co.com.proteccion.cis.retiros.domain.";
    private static final String APLICACION = "import co.com.proteccion.cis.retiros.application.";

    @Test
    @DisplayName("El dominio solo importa Java y dominio")
    void dominioPuro() throws IOException {
        assertThat(importaciones("domain")).isNotEmpty()
                .allMatch(linea -> linea.startsWith(JAVA) || linea.startsWith(DOMINIO));
    }

    @Test
    @DisplayName("La aplicación solo importa Java, dominio y aplicación")
    void aplicacionSinInfraestructura() throws IOException {
        assertThat(importaciones("application")).isNotEmpty()
                .allMatch(linea -> linea.startsWith(JAVA) || linea.startsWith(DOMINIO)
                        || linea.startsWith(APLICACION));
    }

    private static List<String> importaciones(String capa) throws IOException {
        try (Stream<Path> archivos = Files.walk(RAIZ.resolve(capa))) {
            return archivos.filter(archivo -> archivo.toString().endsWith(".java"))
                    .flatMap(ArquitecturaTest::lineas)
                    .filter(linea -> linea.startsWith("import "))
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
