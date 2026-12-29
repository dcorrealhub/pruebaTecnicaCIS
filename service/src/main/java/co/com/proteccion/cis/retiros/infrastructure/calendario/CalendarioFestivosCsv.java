package co.com.proteccion.cis.retiros.infrastructure.calendario;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.core.io.ClassPathResource;

/**
 * Festivos cargados de los recursos {@code calendario/*.csv}. Para agregar un año basta con otro archivo en
 * {@link #VIGENTES}; mientras no esté, RN-11 hace fallar las simulaciones que lo necesiten.
 */
public class CalendarioFestivosCsv implements CalendarioFestivos {

    private static final String LEGADO = "calendario/festivos-legado-2023-2024.csv";
    private static final String VIGENTES = "calendario/festivos-2025-2027.csv";

    private final Set<LocalDate> tablaLegado = leer(LEGADO);
    private final Map<Integer, Set<LocalDate>> porAnio = Stream.concat(tablaLegado.stream(), leer(VIGENTES).stream())
            .collect(Collectors.groupingBy(LocalDate::getYear, Collectors.toUnmodifiableSet()));

    @Override
    public Optional<Set<LocalDate>> festivosDe(int anio) {
        return Optional.ofNullable(porAnio.get(anio));
    }

    @Override
    public Set<LocalDate> tablaLegado() {
        return tablaLegado;
    }

    private static Set<LocalDate> leer(String recurso) {
        try (var lector = new BufferedReader(
                new InputStreamReader(new ClassPathResource(recurso).getInputStream(), StandardCharsets.UTF_8))) {
            return lector.lines().skip(1).filter(linea -> !linea.isBlank())
                    .map(linea -> LocalDate.parse(linea.split(",")[0].strip()))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el calendario " + recurso, e);
        }
    }
}
