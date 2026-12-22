package co.com.proteccion.cis.retiros;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import co.com.proteccion.cis.retiros.soporte.Repositorio;

/** Regla de dependencias de CLAUDE.md: el dominio y la aplicación no conocen frameworks ni infraestructura. */
class ArquitecturaDominioTest {

    private static final String PAQUETE_BASE = "service/src/main/java/co/com/proteccion/cis/retiros";
    private static final List<String> PROHIBIDOS = List.of(
            "org.springframework.",
            "jakarta.",
            "java.sql.",
            "javax.sql.",
            "com.fasterxml.",
            "co.com.proteccion.cis.retiros.infrastructure.");

    @ParameterizedTest
    @ValueSource(strings = {"domain", "application"})
    void noDependeDeFrameworksNiDeInfraestructura(String capa) throws IOException {
        List<String> violaciones = violaciones(capa);

        assertThat(violaciones).isEmpty();
    }

    @Test
    void elDominioNoDependeDeLaCapaDeAplicacion() throws IOException {
        List<String> imports = lineasQueContienen("domain", "co.com.proteccion.cis.retiros.application.");

        assertThat(imports).isEmpty();
    }

    private static List<String> violaciones(String capa) throws IOException {
        List<String> violaciones = new ArrayList<>();
        for (String prohibido : PROHIBIDOS) {
            violaciones.addAll(lineasQueContienen(capa, prohibido));
        }
        return violaciones;
    }

    /** Busca en todo el código y no solo en los imports, para cubrir nombres totalmente calificados. */
    private static List<String> lineasQueContienen(String capa, String texto) throws IOException {
        Path carpeta = Repositorio.raiz().resolve(PAQUETE_BASE).resolve(capa);
        List<Path> fuentes;
        try (Stream<Path> archivos = Files.walk(carpeta)) {
            fuentes = archivos.filter(archivo -> archivo.toString().endsWith(".java")).toList();
        }
        // Sin fuentes la comprobación pasaría sin revisar nada.
        assertThat(fuentes).isNotEmpty();
        List<String> encontradas = new ArrayList<>();
        for (Path fuente : fuentes) {
            Files.readAllLines(fuente, StandardCharsets.UTF_8).stream()
                    .filter(linea -> !linea.strip().startsWith("*") && linea.contains(texto))
                    .forEach(linea -> encontradas.add(fuente.getFileName() + ": " + linea.strip()));
        }
        return encontradas;
    }
}
