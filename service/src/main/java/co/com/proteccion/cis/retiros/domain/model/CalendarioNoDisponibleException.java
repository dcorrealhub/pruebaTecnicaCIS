package co.com.proteccion.cis.retiros.domain.model;

/** RN-11: faltan los festivos de un año necesario para valorar. Nunca se asume que no hay festivos. */
public class CalendarioNoDisponibleException extends RuntimeException {

    private final int anio;

    public CalendarioNoDisponibleException(int anio) {
        super("No hay calendario de festivos cargado para el año " + anio + ".");
        this.anio = anio;
    }

    public int anio() {
        return anio;
    }
}
