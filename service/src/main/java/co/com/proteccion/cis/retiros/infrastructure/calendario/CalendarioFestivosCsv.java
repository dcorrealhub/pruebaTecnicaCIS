package co.com.proteccion.cis.retiros.infrastructure.calendario;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Festivos leídos del classpath; los años cubiertos son los presentes en el archivo. */
@Component
public class CalendarioFestivosCsv implements CalendarioFestivos {

    private final Set<LocalDate> festivos;
    private final Set<Integer> anios;

    @Autowired
    public CalendarioFestivosCsv() {
        this("festivos-colombia-2025-2027.csv");
    }

    CalendarioFestivosCsv(String recurso) {
        festivos = cargar(recurso);
        anios = festivos.stream().map(LocalDate::getYear).collect(Collectors.toSet());
    }

    private static Set<LocalDate> cargar(String recurso) {
        try (var entrada = new ClassPathResource(recurso).getInputStream()) {
            Set<LocalDate> fechas = new String(entrada.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .skip(1) // encabezado
                    .filter(linea -> !linea.isBlank())
                    .map(linea -> LocalDate.parse(linea.split(",", 2)[0]))
                    .collect(Collectors.toSet());
            if (fechas.isEmpty()) {
                throw new IllegalStateException("Calendario de festivos vacío: " + recurso);
            }
            return fechas;
        } catch (IOException | DateTimeParseException e) {
            throw new IllegalStateException("No se pudo cargar el calendario de festivos: " + recurso, e);
        }
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        if (!anios.contains(fecha.getYear())) {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        }
        return festivos.contains(fecha);
    }
}
