package co.com.proteccion.cis.retiros.domain.model.politica;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.time.LocalDate;

/** Qué festivos se reconocen en RN-09 (contradicción D-02). */
public enum PoliticaFestivos {

    /** Calendario cargado por año. Si falta el año, falla (RN-11). */
    VIGENTE {
        @Override
        public boolean esFestivo(LocalDate fecha, CalendarioFestivos calendario) {
            return calendario.festivosDe(fecha.getYear())
                    .orElseThrow(() -> new CalendarioNoDisponibleException(fecha.getYear()))
                    .contains(fecha);
        }
    },

    /** RPG: solo la tabla de 2023 y 2024; desde 2025 no reconoce ningún festivo. */
    LEGADO {
        @Override
        public boolean esFestivo(LocalDate fecha, CalendarioFestivos calendario) {
            return calendario.tablaLegado().contains(fecha);
        }
    };

    public abstract boolean esFestivo(LocalDate fecha, CalendarioFestivos calendario);
}
