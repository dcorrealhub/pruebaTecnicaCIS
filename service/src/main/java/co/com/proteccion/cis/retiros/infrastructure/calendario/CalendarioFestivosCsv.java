package co.com.proteccion.cis.retiros.infrastructure.calendario;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Festivos leídos de un CSV {@code fecha,nombre}. Cubre los años que aparecen en el archivo; para
 * cualquier otro falla, en vez de repetir el defecto D2 del legado.
 */
public class CalendarioFestivosCsv implements CalendarioFestivos {

    public static final String RECURSO = "/calendario/festivos-colombia-2025-2027.csv";

    private final Set<LocalDate> festivos;
    private final Set<Integer> anios;

    public CalendarioFestivosCsv() {
        this(RECURSO);
    }

    CalendarioFestivosCsv(String recurso) {
        festivos = leer(recurso);
        anios = festivos.stream().map(LocalDate::getYear).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        if (!anios.contains(fecha.getYear())) {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        }
        return festivos.contains(fecha);
    }

    private static Set<LocalDate> leer(String recurso) {
        try (InputStream entrada = CalendarioFestivosCsv.class.getResourceAsStream(recurso)) {
            if (entrada == null) {
                throw new IllegalStateException("No existe el calendario de festivos " + recurso);
            }
            var lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8));
            return lector.lines()
                    .skip(1)
                    .filter(linea -> !linea.isBlank())
                    .map(linea -> LocalDate.parse(linea.split(",", 2)[0].trim()))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
