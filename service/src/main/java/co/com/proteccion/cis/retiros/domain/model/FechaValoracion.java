package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;

/** RN-10: hasta el día de corte se valora el mismo día; después, el primer día hábil posterior. */
public final class FechaValoracion {

    private static final int DIA_CORTE = 25;

    private FechaValoracion() {
    }

    public static LocalDate para(LocalDate radicacion, Calendario calendario) {
        if (radicacion.getDayOfMonth() <= DIA_CORTE) {
            return radicacion;
        }
        LocalDate fecha = radicacion.plusDays(1);
        while (!calendario.esHabil(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }
}
