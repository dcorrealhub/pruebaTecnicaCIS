package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaFestivos;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * RN-08: después del día 25 se valora el siguiente día hábil; hasta el 25, el mismo día aunque no sea hábil.
 *
 * <p>RN-09: un día hábil no es sábado, domingo ni festivo. RN-11: si faltan los festivos del año, falla.
 */
final class ReglaFechaValoracion {

    private static final int DIA_CORTE = 25;

    private final PoliticaFestivos politica;
    private final CalendarioFestivos calendario;

    ReglaFechaValoracion(PoliticaFestivos politica, CalendarioFestivos calendario) {
        this.politica = politica;
        this.calendario = calendario;
    }

    LocalDate valorar(LocalDate radicacion) {
        if (!pasaElCorte(radicacion)) {
            return radicacion;
        }
        LocalDate fecha = radicacion.plusDays(1);
        while (!esHabil(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    List<ReglaAplicada> explicar(LocalDate radicacion, LocalDate valoracion) {
        if (!pasaElCorte(radicacion)) {
            return List.of(ReglaAplicada.calculo("RN-08", null,
                    "Se radicó hasta el día " + DIA_CORTE + "; se valora el mismo día."));
        }
        return List.of(
                ReglaAplicada.calculo("RN-08", null,
                        "Se radicó después del día " + DIA_CORTE + "; se valora el siguiente día hábil."),
                ReglaAplicada.calculo("RN-09", politica, "El siguiente día hábil es " + valoracion + "."));
    }

    private static boolean pasaElCorte(LocalDate radicacion) {
        return radicacion.getDayOfMonth() > DIA_CORTE;
    }

    private boolean esHabil(LocalDate fecha) {
        return fecha.getDayOfWeek() != DayOfWeek.SATURDAY
                && fecha.getDayOfWeek() != DayOfWeek.SUNDAY
                && !politica.esFestivo(fecha, calendario);
    }
}
