package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Constructor de solicitudes de prueba. Parte de una solicitud de vivienda que se aprueba por el total. */
public final class Solicitudes {

    private String radicacion = "2025-06-10";
    private String motivo = "VI";
    private String afiliacion = "2015-01-15";
    private String saldo = "1000000.00";
    private String embargos = "0.00";
    private String matricula = "0";
    private String monto = "500000";

    private Solicitudes() {
    }

    public static Solicitudes vivienda() {
        return new Solicitudes();
    }

    public static Solicitudes educacion(String matricula) {
        return new Solicitudes().motivo("ED").matricula(matricula);
    }

    public Solicitudes radicadaEl(String fecha) {
        radicacion = fecha;
        return this;
    }

    public Solicitudes motivo(String codigo) {
        motivo = codigo;
        return this;
    }

    public Solicitudes afiliadoEl(String fecha) {
        afiliacion = fecha;
        return this;
    }

    public Solicitudes saldo(String valor) {
        saldo = valor;
        return this;
    }

    public Solicitudes embargos(String valor) {
        embargos = valor;
        return this;
    }

    public Solicitudes matricula(String valor) {
        matricula = valor;
        return this;
    }

    public Solicitudes monto(String valor) {
        monto = valor;
        return this;
    }

    public SolicitudRetiro crear() {
        return new SolicitudRetiro(fecha(radicacion), motivo, fecha(afiliacion), decimal(saldo), decimal(embargos),
                decimal(matricula), decimal(monto));
    }

    private static LocalDate fecha(String valor) {
        return valor == null ? null : LocalDate.parse(valor);
    }

    private static BigDecimal decimal(String valor) {
        return valor == null ? null : new BigDecimal(valor);
    }
}
