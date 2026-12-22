package co.com.proteccion.cis.retiros.soporte;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Ubica archivos del repositorio sin depender de la carpeta desde la que se ejecute Maven. */
public final class Repositorio {

    private static final String MARCA_DE_RAIZ = "golden/casos.csv";

    private Repositorio() {
    }

    /** Carpeta {@code target} del módulo, deducida de donde están las clases de prueba compiladas. */
    public static Path carpetaTarget() {
        return clasesDePrueba().getParent();
    }

    public static Path raiz() {
        for (Path actual = clasesDePrueba(); actual != null; actual = actual.getParent()) {
            if (Files.isRegularFile(actual.resolve(MARCA_DE_RAIZ))) {
                return actual;
            }
        }
        throw new IllegalStateException("No se encontró " + MARCA_DE_RAIZ + " en ninguna carpeta superior");
    }

    public static List<String> lineas(String rutaRelativa) {
        try {
            return Files.readAllLines(raiz().resolve(rutaRelativa), StandardCharsets.UTF_8);
        } catch (IOException error) {
            throw new UncheckedIOException("No se pudo leer " + rutaRelativa, error);
        }
    }

    private static Path clasesDePrueba() {
        try {
            return Path.of(Repositorio.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException error) {
            throw new IllegalStateException("Ruta de clases no válida", error);
        }
    }
}
