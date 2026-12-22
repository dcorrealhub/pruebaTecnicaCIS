package co.com.proteccion.cis.retiros.infrastructure.calendario;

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
 * Calendario leído de un CSV del classpath, con encabezado y la fecha ISO en la primera columna.
 *
 * <p>La tabla del legado solo cubre 2023 y 2024. Se conserva así por paridad (deuda DT-03).
 */
public final class CalendarioFestivosCsv implements CalendarioFestivos {

    public static final String TABLA_LEGADO = "/calendario/festivos-legado.csv";

    private static final int LINEAS_ENCABEZADO = 1;
    private static final String SEPARADOR = ",";

    private final Set<LocalDate> festivos;

    public CalendarioFestivosCsv(String recurso) {
        this.festivos = leer(recurso);
        if (festivos.isEmpty()) {
            throw new IllegalStateException("El calendario de festivos está vacío: " + recurso);
        }
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        return festivos.contains(fecha);
    }

    private static Set<LocalDate> leer(String recurso) {
        InputStream entrada = CalendarioFestivosCsv.class.getResourceAsStream(recurso);
        if (entrada == null) {
            throw new IllegalStateException("No existe el calendario de festivos: " + recurso);
        }
        try (var lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            return lector.lines()
                    .skip(LINEAS_ENCABEZADO)
                    .filter(linea -> !linea.isBlank())
                    .map(linea -> LocalDate.parse(linea.split(SEPARADOR)[0].trim()))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el calendario de festivos: " + recurso, e);
        }
    }
}
