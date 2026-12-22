package co.com.proteccion.cis.retiros.domain.port;

/** Falta el calendario del año necesario. Nunca se valora sin calendario, para no repetir D2. */
public class CalendarioNoDisponibleException extends RuntimeException {

    public CalendarioNoDisponibleException(int anio) {
        super("No hay calendario de festivos para el año " + anio);
    }
}
