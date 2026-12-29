package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/** Festivos que necesita RN-09. */
public interface CalendarioFestivos {

    /** Festivos cargados para un año, o vacío si no se ha cargado ese año (RN-11). */
    Optional<Set<LocalDate>> festivosDe(int anio);

    /** Tabla original del programa RPG (2023 y 2024), para la política {@code LEGADO}. */
    Set<LocalDate> tablaLegado();
}
