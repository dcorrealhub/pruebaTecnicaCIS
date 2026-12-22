package co.com.proteccion.cis.retiros.paridad;

import java.time.LocalDate;
import java.util.Set;

import co.com.proteccion.cis.retiros.domain.port.Calendario;

/** Calendario del legado: solo su tabla interna y ningún aviso fuera de los años que cubre. Solo en pruebas. */
final class CalendarioLegado implements Calendario {

    private final Set<LocalDate> tablaDelPrograma;

    CalendarioLegado(Set<LocalDate> tablaDelPrograma) {
        this.tablaDelPrograma = Set.copyOf(tablaDelPrograma);
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        return tablaDelPrograma.contains(fecha);
    }
}
