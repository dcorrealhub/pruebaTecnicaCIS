package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Solicitud sintética aprobable; cada prueba cambia solo lo que le interesa. */
final class SolicitudDePrueba {

    private LocalDate radicacion = LocalDate.of(2025, 3, 10);
    private String motivo = "VI";
    private LocalDate afiliacion = LocalDate.of(2020, 1, 15);
    private String saldo = "1000000.00";
    private String embargos = "0.00";
    private String matricula = "0";
    private String monto = "100000";

    static SolicitudDePrueba vivienda() {
        return new SolicitudDePrueba();
    }

    static SolicitudDePrueba educacion(String matricula) {
        SolicitudDePrueba solicitud = new SolicitudDePrueba().motivo("ED");
        solicitud.matricula = matricula;
        return solicitud;
    }

    SolicitudDePrueba motivo(String valor) {
        motivo = valor;
        return this;
    }

    SolicitudDePrueba radicada(String fecha) {
        radicacion = LocalDate.parse(fecha);
        return this;
    }

    SolicitudDePrueba afiliado(String fecha) {
        afiliacion = LocalDate.parse(fecha);
        return this;
    }

    SolicitudDePrueba saldo(String valor) {
        saldo = valor;
        return this;
    }

    SolicitudDePrueba embargos(String valor) {
        embargos = valor;
        return this;
    }

    SolicitudDePrueba monto(String valor) {
        monto = valor;
        return this;
    }

    SolicitudRetiro crear() {
        return new SolicitudRetiro(radicacion, motivo, afiliacion, new BigDecimal(saldo),
                new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(monto));
    }
}
