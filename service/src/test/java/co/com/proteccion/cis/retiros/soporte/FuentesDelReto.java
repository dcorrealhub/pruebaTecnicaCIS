package co.com.proteccion.cis.retiros.soporte;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Lee las fuentes originales del reto (RPG, calendario y casos dorados) sin pasar por el servicio,
 * para que las pruebas no dependan de las copias que usa el código que se está probando.
 */
public final class FuentesDelReto {

    private static final Path RAIZ = Path.of("..");

    private FuentesDelReto() {
    }

    /** Tabla {@code **CTDATA FES} del programa RPG. */
    public static Set<LocalDate> festivosDelRpg() {
        // El programa también menciona "**CTDATA FES" en un comentario: la tabla empieza en la línea que es solo eso.
        return leer("legacy/RETCES01.rpgle").lines()
                .map(String::strip)
                .dropWhile(linea -> !linea.equals("**CTDATA FES"))
                .skip(1)
                .filter(linea -> !linea.isEmpty())
                .map(LocalDate::parse)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** Calendario de referencia 2025-2027. */
    public static Set<LocalDate> festivosDelCalendario() {
        return leer("docs/festivos-colombia-2025-2027.csv").lines()
                .skip(1)
                .filter(linea -> !linea.isBlank())
                .map(linea -> LocalDate.parse(linea.split(",")[0]))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** Puerto del calendario respaldado por las fuentes originales. */
    public static CalendarioFestivos calendario() {
        Set<LocalDate> legado = festivosDelRpg();
        Set<LocalDate> todos = new TreeSet<>(legado);
        todos.addAll(festivosDelCalendario());
        Map<Integer, Set<LocalDate>> porAnio =
                todos.stream().collect(Collectors.groupingBy(LocalDate::getYear, Collectors.toSet()));
        return new CalendarioFestivos() {
            @Override
            public Optional<Set<LocalDate>> festivosDe(int anio) {
                return Optional.ofNullable(porAnio.get(anio));
            }

            @Override
            public Set<LocalDate> tablaLegado() {
                return legado;
            }
        };
    }

    public static List<CasoDorado> casosDorados() {
        return leer("golden/casos.csv").lines()
                .skip(1)
                .filter(linea -> !linea.isBlank())
                .map(CasoDorado::desdeCsv)
                .toList();
    }

    private static String leer(String ruta) {
        try {
            return Files.readString(RAIZ.resolve(ruta));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
