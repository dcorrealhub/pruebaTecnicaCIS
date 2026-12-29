package co.com.proteccion.cis.retiros.domain.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

/** RN-09 y RN-10: fecha de valoración (subrutina srFecVal). */
public final class CalculadoraFechaValoracion {

    private static final int DIA_CORTE = 25;
    private static final LocalDate DOMINGO_REFERENCIA = LocalDate.of(2000, 1, 2);
    private static final int DOMINGO = 0;
    private static final int SABADO = 6;

    private final CalendarioFestivos calendario;

    public CalculadoraFechaValoracion(CalendarioFestivos calendario) {
        this.calendario = Objects.requireNonNull(calendario, "calendario");
    }

    public LocalDate calcular(LocalDate fechaRadicacion) {
        if (fechaRadicacion.getDayOfMonth() <= DIA_CORTE) {
            return fechaRadicacion;
        }
        LocalDate fecha = fechaRadicacion.plusDays(1);
        while (esFinDeSemana(fecha) || calendario.esFestivo(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    /** Conserva el signo del residuo, como %REM: antes del 2000-01-02 un sábado da -1 y no se omite (caso borde B17). */
    private static boolean esFinDeSemana(LocalDate fecha) {
        long diaSemana = ChronoUnit.DAYS.between(DOMINGO_REFERENCIA, fecha) % 7;
        return diaSemana == DOMINGO || diaSemana == SABADO;
    }
}
