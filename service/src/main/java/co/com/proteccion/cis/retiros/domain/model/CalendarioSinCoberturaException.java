package co.com.proteccion.cis.retiros.domain.model;

/** No hay festivos cargados para el año que se necesita; calcular sin ellos daría una fecha errónea. */
public class CalendarioSinCoberturaException extends RuntimeException {

    public CalendarioSinCoberturaException(int anio) {
        super("No hay calendario de festivos para el año " + anio);
    }
}
