package co.com.proteccion.cis.retiros.infrastructure.persistence;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

/** Lee festivos de recursos del classpath: CSV con encabezado y la fecha ISO en la primera columna. */
public final class CargadorFestivos {

    public static final String TABLA_DEL_PROGRAMA = "festivos/programa-2023-2024.csv";
    public static final String CALENDARIO_VIGENTE = "festivos/colombia-2025-2027.csv";

    private CargadorFestivos() {
    }

    /** Falla si el recurso no existe o no trae fechas: un calendario vacío daría resultados erróneos en silencio. */
    public static Set<LocalDate> cargar(String recurso) {
        try (InputStream entrada = CargadorFestivos.class.getClassLoader().getResourceAsStream(recurso)) {
            if (entrada == null) {
                throw new IllegalStateException("No existe el recurso de festivos " + recurso);
            }
            Set<LocalDate> festivos = leer(new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8)));
            if (festivos.isEmpty()) {
                throw new IllegalStateException("El recurso de festivos no tiene fechas: " + recurso);
            }
            return festivos;
        } catch (IOException error) {
            throw new UncheckedIOException("No se pudo leer " + recurso, error);
        }
    }

    private static Set<LocalDate> leer(BufferedReader lector) {
        return lector.lines()
                .skip(1)
                .filter(linea -> !linea.isBlank())
                .map(linea -> LocalDate.parse(linea.split(",", -1)[0].trim()))
                .collect(Collectors.toUnmodifiableSet());
    }
}
