package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class CalendarioFes {
    private static final LocalDate DOMINGO_REF = LocalDate.of(2000, 1, 2);
    // RETCES01, **CTDATA FES (líneas 189–224).
    private static final Set<LocalDate> FESTIVOS = Stream.of(
            "2023-01-01", "2023-01-09", "2023-03-20", "2023-04-06", "2023-04-07", "2023-05-01",
            "2023-05-22", "2023-06-12", "2023-06-19", "2023-07-03", "2023-07-20", "2023-08-07",
            "2023-08-21", "2023-10-16", "2023-11-06", "2023-11-13", "2023-12-08", "2023-12-25",
            "2024-01-01", "2024-01-08", "2024-03-25", "2024-03-28", "2024-03-29", "2024-05-01",
            "2024-05-13", "2024-06-03", "2024-06-10", "2024-07-01", "2024-07-20", "2024-08-07",
            "2024-08-19", "2024-10-14", "2024-11-04", "2024-11-11", "2024-12-08", "2024-12-25"
    ).map(LocalDate::parse).collect(Collectors.toUnmodifiableSet());

    static LocalDate valorar(LocalDate radicacion) {
        if (radicacion.getDayOfMonth() <= 25) {
            return radicacion;
        }
        LocalDate fecha = radicacion;
        do {
            fecha = fecha.plusDays(1);
            if (fecha.getYear() > 9999) {
                throw new ArithmeticException("Fecha fuera de rango ISO del legado");
            }
        } while (inhabil(fecha));
        return fecha;
    }

    private static boolean inhabil(LocalDate fecha) {
        long residuo = ChronoUnit.DAYS.between(DOMINGO_REF, fecha) % 7;
        return residuo == 0 || residuo == 6 || FESTIVOS.contains(fecha);
    }
}
