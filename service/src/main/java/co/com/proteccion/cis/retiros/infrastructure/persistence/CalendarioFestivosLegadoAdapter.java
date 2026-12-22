package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivosPort;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Set;

/**
 * Replica exactamente la tabla {@code **CTDATA FES} embebida en legacy/RETCES01.rpgle
 * (líneas 189-224), que solo cubre festivos hasta el 25/12/2024. A propósito NO se usa
 * docs/festivos-colombia-2025-2027.csv: usarlo rompería la paridad en 5 casos dorados
 * (ver docs/adr/0001-precedencia-fuentes-y-paridad-con-el-legado.md, pregunta de negocio #2).
 */
@Component
public class CalendarioFestivosLegadoAdapter implements CalendarioFestivosPort {

    private static final Set<LocalDate> FESTIVOS = Set.of(
            LocalDate.of(2023, 1, 1), LocalDate.of(2023, 1, 9), LocalDate.of(2023, 3, 20),
            LocalDate.of(2023, 4, 6), LocalDate.of(2023, 4, 7), LocalDate.of(2023, 5, 1),
            LocalDate.of(2023, 5, 22), LocalDate.of(2023, 6, 12), LocalDate.of(2023, 6, 19),
            LocalDate.of(2023, 7, 3), LocalDate.of(2023, 7, 20), LocalDate.of(2023, 8, 7),
            LocalDate.of(2023, 8, 21), LocalDate.of(2023, 10, 16), LocalDate.of(2023, 11, 6),
            LocalDate.of(2023, 11, 13), LocalDate.of(2023, 12, 8), LocalDate.of(2023, 12, 25),
            LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 8), LocalDate.of(2024, 3, 25),
            LocalDate.of(2024, 3, 28), LocalDate.of(2024, 3, 29), LocalDate.of(2024, 5, 1),
            LocalDate.of(2024, 5, 13), LocalDate.of(2024, 6, 3), LocalDate.of(2024, 6, 10),
            LocalDate.of(2024, 7, 1), LocalDate.of(2024, 7, 20), LocalDate.of(2024, 8, 7),
            LocalDate.of(2024, 8, 19), LocalDate.of(2024, 10, 14), LocalDate.of(2024, 11, 4),
            LocalDate.of(2024, 11, 11), LocalDate.of(2024, 12, 8), LocalDate.of(2024, 12, 25)
    );

    @Override
    public boolean esFestivo(LocalDate fecha) {
        return FESTIVOS.contains(fecha);
    }
}
