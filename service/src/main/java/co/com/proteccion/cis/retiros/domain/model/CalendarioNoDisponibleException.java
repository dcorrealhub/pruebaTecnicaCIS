package co.com.proteccion.cis.retiros.domain.model;

/** No hay calendario de festivos cargado para el año consultado. */
public class CalendarioNoDisponibleException extends RuntimeException {

    public CalendarioNoDisponibleException(int anio) {
        super("No hay calendario de festivos para el año " + anio);
    }
}
