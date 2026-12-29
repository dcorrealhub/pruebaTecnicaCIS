package co.com.proteccion.cis.retiros;

import java.math.BigDecimal;
import java.time.LocalDate;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** Solicitud de vivienda aprobable; cada prueba cambia solo lo que le interesa. */
public final class SolicitudDePrueba {

    private String radicacion = "2026-03-10";
    private String motivo = "VI";
    private String afiliacion = "2020-01-01";
    private String saldo = "1000000";
    private String embargos = "0";
    private String matricula = "0";
    private String monto = "500000";

    public static SolicitudDePrueba vivienda() {
        return new SolicitudDePrueba();
    }

    public static SolicitudDePrueba educacion(String matricula) {
        SolicitudDePrueba solicitud = new SolicitudDePrueba().motivo("ED");
        solicitud.matricula = matricula;
        return solicitud;
    }

    public SolicitudDePrueba radicada(String fecha) {
        this.radicacion = fecha;
        return this;
    }

    public SolicitudDePrueba motivo(String valor) {
        this.motivo = valor;
        return this;
    }

    public SolicitudDePrueba afiliada(String fecha) {
        this.afiliacion = fecha;
        return this;
    }

    public SolicitudDePrueba saldo(String valor) {
        this.saldo = valor;
        return this;
    }

    public SolicitudDePrueba embargos(String valor) {
        this.embargos = valor;
        return this;
    }

    public SolicitudDePrueba matricula(String valor) {
        this.matricula = valor;
        return this;
    }

    public SolicitudDePrueba monto(String valor) {
        this.monto = valor;
        return this;
    }

    public SolicitudRetiro crear() {
        return new SolicitudRetiro(
                fecha(radicacion), motivo, fecha(afiliacion),
                importe(saldo), importe(embargos), importe(matricula), importe(monto));
    }

    private static LocalDate fecha(String valor) {
        return valor == null ? null : LocalDate.parse(valor);
    }

    private static BigDecimal importe(String valor) {
        return valor == null ? null : new BigDecimal(valor);
    }
}
