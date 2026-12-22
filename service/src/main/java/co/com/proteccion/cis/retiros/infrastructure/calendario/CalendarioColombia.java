package co.com.proteccion.cis.retiros.infrastructure.calendario;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import org.springframework.stereotype.Component;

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
 * Festivos de Colombia de 2023 a 2027 (RN-15): los de la tabla de RETCES01 más los del calendario
 * de referencia del repositorio (ADR 0002). Fuera de esos años solo se saltan fines de semana (S-6).
 */
@Component
public class CalendarioColombia implements CalendarioFestivos {

    private static final String ARCHIVO = "/festivos/colombia-2023-2027.csv";

    private final Set<LocalDate> festivos = leer();

    @Override
    public boolean esFestivo(LocalDate fecha) {
        return festivos.contains(fecha);
    }

    /** Si el archivo falta o tiene una fecha inválida, el servicio no arranca: es mejor que valorar mal. */
    private static Set<LocalDate> leer() {
        try (InputStream entrada = CalendarioColombia.class.getResourceAsStream(ARCHIVO)) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontró el calendario " + ARCHIVO);
            }
            return new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8)).lines()
                    .skip(1).filter(linea -> !linea.isBlank()).map(linea -> LocalDate.parse(linea.trim()))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
