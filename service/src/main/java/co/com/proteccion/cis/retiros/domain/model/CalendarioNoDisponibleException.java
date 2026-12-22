package co.com.proteccion.cis.retiros.domain.model;

/** No hay calendario de festivos para un año requerido. No se supone que el año carece de festivos. */
public class CalendarioNoDisponibleException extends RuntimeException {

    private final int anio;

    public CalendarioNoDisponibleException(int anio) {
        super("No hay calendario de festivos para el año " + anio);
        this.anio = anio;
    }

    public int anio() {
        return anio;
    }
}
