package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import java.time.LocalDate;
import java.util.List;

/** RN-08: después del día 25 se valora el siguiente día hábil; hasta el 25, el mismo día aunque no sea hábil. */
final class ReglaFechaValoracion {

    private static final int DIA_CORTE = 25;

    private final ReglaDiaHabil diaHabil;

    ReglaFechaValoracion(ReglaDiaHabil diaHabil) {
        this.diaHabil = diaHabil;
    }

    LocalDate valorar(LocalDate radicacion) {
        return pasaElCorte(radicacion) ? diaHabil.siguienteA(radicacion) : radicacion;
    }

    List<ReglaAplicada> explicar(LocalDate radicacion, LocalDate valoracion) {
        if (!pasaElCorte(radicacion)) {
            return List.of(ReglaAplicada.calculo("RN-08", null,
                    "Se radicó hasta el día " + DIA_CORTE + "; se valora el mismo día."));
        }
        return List.of(
                ReglaAplicada.calculo("RN-08", null,
                        "Se radicó después del día " + DIA_CORTE + "; se valora el siguiente día hábil."),
                diaHabil.explicar(valoracion));
    }

    private static boolean pasaElCorte(LocalDate radicacion) {
        return radicacion.getDayOfMonth() > DIA_CORTE;
    }
}
