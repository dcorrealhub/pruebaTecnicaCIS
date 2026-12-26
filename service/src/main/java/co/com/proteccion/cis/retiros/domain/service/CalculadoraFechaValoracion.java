package co.com.proteccion.cis.retiros.domain.service;

import co.com.proteccion.cis.retiros.domain.model.FechaValoracionFueraDeRangoException;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Fecha de valoración: RN-13 y RN-14. */
public class CalculadoraFechaValoracion {

    private static final int DIA_CORTE = 25;
    private static final LocalDate DOMINGO_REFERENCIA = LocalDate.of(2000, 1, 2);
    private static final LocalDate ULTIMA_FECHA_RPG = LocalDate.of(9999, 12, 31);

    private final CalendarioFestivos festivos;

    public CalculadoraFechaValoracion(CalendarioFestivos festivos) {
        this.festivos = festivos;
    }

    public LocalDate calcular(LocalDate fechaRadicacion) {
        // RN-13: hasta el día de corte se valora ese mismo día, aunque no sea hábil.
        if (fechaRadicacion.getDayOfMonth() <= DIA_CORTE) {
            return fechaRadicacion;
        }
        // RN-14: después del corte, el siguiente día hábil.
        LocalDate fecha = diaSiguiente(fechaRadicacion);
        while (esNoHabil(fecha)) {
            fecha = diaSiguiente(fecha);
        }
        return fecha;
    }

    private static LocalDate diaSiguiente(LocalDate fecha) {
        if (!fecha.isBefore(ULTIMA_FECHA_RPG)) {
            throw new FechaValoracionFueraDeRangoException(); // C-8
        }
        return fecha.plusDays(1);
    }

    private boolean esNoHabil(LocalDate fecha) {
        // No usar getDayOfWeek(): en el RPG el resto conserva el signo, así que un sábado
        // anterior a la referencia da -1, no 6, y no se reconoce como sábado (L169).
        long diaSemana = ChronoUnit.DAYS.between(DOMINGO_REFERENCIA, fecha) % 7;
        return diaSemana == 0 || diaSemana == 6 || festivos.esFestivo(fecha);
    }
}
