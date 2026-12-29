package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaFestivos;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * RN-09: un día hábil no es sábado, domingo ni festivo.
 *
 * <p>RN-11: si faltan los festivos del año, la política vigente falla en lugar de asumir que no hay.
 */
final class ReglaDiaHabil {

    private final PoliticaFestivos politica;
    private final CalendarioFestivos calendario;

    ReglaDiaHabil(PoliticaFestivos politica, CalendarioFestivos calendario) {
        this.politica = politica;
        this.calendario = calendario;
    }

    LocalDate siguienteA(LocalDate fecha) {
        LocalDate siguiente = fecha.plusDays(1);
        while (!esHabil(siguiente)) {
            siguiente = siguiente.plusDays(1);
        }
        return siguiente;
    }

    ReglaAplicada explicar(LocalDate valoracion) {
        return ReglaAplicada.calculo("RN-09", politica, "El siguiente día hábil es " + valoracion + ".");
    }

    private boolean esHabil(LocalDate fecha) {
        return fecha.getDayOfWeek() != DayOfWeek.SATURDAY
                && fecha.getDayOfWeek() != DayOfWeek.SUNDAY
                && !politica.esFestivo(fecha, calendario);
    }
}
