package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Calendario;

/** Da el calendario vigente: los festivos cargados y, con ellos, los años cubiertos (RN-11). */
public interface CalendarioFestivos {

    Calendario vigente();
}
