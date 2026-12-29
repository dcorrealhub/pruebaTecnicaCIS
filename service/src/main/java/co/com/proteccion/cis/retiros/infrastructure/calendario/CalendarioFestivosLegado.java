package co.com.proteccion.cis.retiros.infrastructure.calendario;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

/** Copia de la tabla CTDATA FES de RETCES01: 36 festivos de 2023 y 2024. */
public final class CalendarioFestivosLegado implements CalendarioFestivos {

    // MEJORA M2: la tabla del legado venció en 2024 y desde 2025 solo se omiten fines de semana; negocio pide el
    // siguiente día hábil real. No corregir sin aprobación.
    private static final String RECURSO = "/calendario/festivos-legado.txt";

    private final Set<LocalDate> festivos;

    public CalendarioFestivosLegado() {
        this.festivos = cargar();
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        return festivos.contains(fecha);
    }

    public Set<LocalDate> festivos() {
        return festivos;
    }

    private static Set<LocalDate> cargar() {
        try (InputStream recurso = CalendarioFestivosLegado.class.getResourceAsStream(RECURSO)) {
            if (recurso == null) {
                throw new IllegalStateException("No se encontró el calendario " + RECURSO);
            }
            var lector = new BufferedReader(new InputStreamReader(recurso, StandardCharsets.UTF_8));
            return lector.lines()
                    .map(String::strip)
                    .filter(linea -> !linea.isEmpty())
                    .map(LocalDate::parse)
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
