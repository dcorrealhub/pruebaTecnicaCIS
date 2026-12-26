package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.domain.model.Calendario;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lee las fuentes de referencia versionadas en la raíz del repositorio. */
public final class Fuentes {

    private static final Path RAIZ = Path.of("..");

    private Fuentes() {
    }

    public static List<String> lineas(String ruta) {
        try {
            return Files.readAllLines(RAIZ.resolve(ruta));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Filas de un CSV sin comillas, con el nombre de cada columna. */
    public static List<Map<String, String>> csv(String ruta) {
        List<String> lineas = lineas(ruta).stream().filter(l -> !l.isBlank()).toList();
        String[] columnas = lineas.get(0).split(",", -1);
        List<Map<String, String>> filas = new ArrayList<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] celdas = linea.split(",", -1);
            if (celdas.length != columnas.length) {
                throw new IllegalStateException(ruta + ": columnas inesperadas en " + linea);
            }
            Map<String, String> fila = new LinkedHashMap<>();
            for (int i = 0; i < columnas.length; i++) {
                fila.put(columnas[i], celdas[i]);
            }
            filas.add(fila);
        }
        return filas;
    }

    /** Tabla compilada del RPG. Exige las 36 fechas de su dim(36): leerla a medias falsea la paridad. */
    public static Set<LocalDate> festivosDelRpg() {
        List<String> lineas = lineas("legacy/RETCES01.rpgle");
        Set<LocalDate> fechas = new HashSet<>();
        for (String linea : lineas.subList(lineas.indexOf("**CTDATA FES") + 1, lineas.size())) {
            if (!linea.isBlank()) {
                fechas.add(LocalDate.parse(linea.strip()));
            }
        }
        if (fechas.size() != 36) {
            throw new IllegalStateException("Se esperaban 36 festivos del RPG y se leyeron " + fechas.size());
        }
        return fechas;
    }

    public static Map<LocalDate, String> festivosDelCsv() {
        Map<LocalDate, String> festivos = new LinkedHashMap<>();
        csv("docs/festivos-colombia-2025-2027.csv")
                .forEach(f -> festivos.put(LocalDate.parse(f.get("fecha")), f.get("nombre")));
        if (festivos.size() != 53) {
            throw new IllegalStateException("Se esperaban 53 festivos del CSV y se leyeron " + festivos.size());
        }
        return festivos;
    }

    public static Calendario calendario() {
        Set<LocalDate> festivos = festivosDelRpg();
        festivos.addAll(festivosDelCsv().keySet());
        return new Calendario(festivos);
    }
}
