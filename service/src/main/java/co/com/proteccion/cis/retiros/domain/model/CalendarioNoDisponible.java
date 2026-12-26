package co.com.proteccion.cis.retiros.domain.model;

/** RN-11: se necesita saber si una fecha es hábil y su año no tiene festivos cargados. */
public class CalendarioNoDisponible extends RuntimeException {

    private final int anio;

    public CalendarioNoDisponible(int anio) {
        super("No hay calendario de festivos para el año " + anio);
        this.anio = anio;
    }

    public int anio() {
        return anio;
    }
}
