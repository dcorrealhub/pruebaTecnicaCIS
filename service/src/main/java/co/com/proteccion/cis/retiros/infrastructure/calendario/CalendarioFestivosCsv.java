package co.com.proteccion.cis.retiros.infrastructure.calendario;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.CalendarioNoDisponibleException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

/** Festivos de un CSV {@code fecha,nombre}. Los años cubiertos son los que aparecen en el archivo. */
public final class CalendarioFestivosCsv implements CalendarioFestivos {

    private final Set<LocalDate> festivos;
    private final Set<Integer> aniosCubiertos;

    public CalendarioFestivosCsv(String recurso) {
        this.festivos = leer(recurso);
        this.aniosCubiertos = festivos.stream().map(LocalDate::getYear).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        if (!aniosCubiertos.contains(fecha.getYear())) {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        }
        return festivos.contains(fecha);
    }

    private static Set<LocalDate> leer(String recurso) {
        InputStream entrada = CalendarioFestivosCsv.class.getResourceAsStream(recurso);
        if (entrada == null) {
            throw new IllegalStateException("No existe el calendario de festivos " + recurso);
        }
        try (var lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            return lector.lines()
                    .skip(1)
                    .filter(linea -> !linea.isBlank())
                    .map(linea -> LocalDate.parse(linea.split(",", 2)[0].trim()))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
