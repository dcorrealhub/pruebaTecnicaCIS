package co.com.proteccion.cis.retiros.soporte;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Solicitud VI aprobable por defecto; cada prueba cambia solo el dato que le importa. */
public final class SolicitudDePrueba {

    private LocalDate radicacion = LocalDate.of(2026, 3, 10);
    private String motivo = "VI";
    private LocalDate afiliacion = LocalDate.of(2010, 1, 1);
    private String saldo = "1000000.00";
    private String embargos = "0.00";
    private String matricula = "0";
    private String monto = "500000";

    private SolicitudDePrueba() {
    }

    public static SolicitudDePrueba aprobable() {
        return new SolicitudDePrueba();
    }

    public SolicitudDePrueba radicada(String fecha) {
        radicacion = LocalDate.parse(fecha);
        return this;
    }

    public SolicitudDePrueba motivo(String valor) {
        motivo = valor;
        return this;
    }

    public SolicitudDePrueba afiliada(String fecha) {
        afiliacion = LocalDate.parse(fecha);
        return this;
    }

    public SolicitudDePrueba saldo(String valor) {
        saldo = valor;
        return this;
    }

    public SolicitudDePrueba embargos(String valor) {
        embargos = valor;
        return this;
    }

    public SolicitudDePrueba matricula(String valor) {
        matricula = valor;
        return this;
    }

    public SolicitudDePrueba monto(String valor) {
        monto = valor;
        return this;
    }

    public SolicitudRetiro crear() {
        return new SolicitudRetiro(radicacion, motivo, afiliacion, new BigDecimal(saldo), new BigDecimal(embargos),
                new BigDecimal(matricula), new BigDecimal(monto));
    }
}
