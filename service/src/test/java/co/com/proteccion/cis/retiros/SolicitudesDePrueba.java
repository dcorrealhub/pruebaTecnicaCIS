package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Solicitudes ficticias reutilizables. La base es de vivienda, cumple antigüedad y se aprueba completa.
 */
public record SolicitudesDePrueba(
        String radicacion, String motivo, String afiliacion,
        String saldo, String embargos, String matricula, String monto) {

    public static SolicitudesDePrueba vivienda() {
        return new SolicitudesDePrueba("2026-03-10", "VI", "2020-01-15", "1000000.00", "0.00", "0", "100000");
    }

    public static SolicitudesDePrueba educacion() {
        return vivienda().conMotivo("ED").conMatricula("500000");
    }

    public SolicitudesDePrueba conRadicacion(String valor) {
        return new SolicitudesDePrueba(valor, motivo, afiliacion, saldo, embargos, matricula, monto);
    }

    public SolicitudesDePrueba conMotivo(String valor) {
        return new SolicitudesDePrueba(radicacion, valor, afiliacion, saldo, embargos, matricula, monto);
    }

    public SolicitudesDePrueba conAfiliacion(String valor) {
        return new SolicitudesDePrueba(radicacion, motivo, valor, saldo, embargos, matricula, monto);
    }

    public SolicitudesDePrueba conSaldo(String valor) {
        return new SolicitudesDePrueba(radicacion, motivo, afiliacion, valor, embargos, matricula, monto);
    }

    public SolicitudesDePrueba conEmbargos(String valor) {
        return new SolicitudesDePrueba(radicacion, motivo, afiliacion, saldo, valor, matricula, monto);
    }

    public SolicitudesDePrueba conMatricula(String valor) {
        return new SolicitudesDePrueba(radicacion, motivo, afiliacion, saldo, embargos, valor, monto);
    }

    public SolicitudesDePrueba conMonto(String valor) {
        return new SolicitudesDePrueba(radicacion, motivo, afiliacion, saldo, embargos, matricula, valor);
    }

    public SolicitudRetiro crear() {
        return new SolicitudRetiro(LocalDate.parse(radicacion), motivo, LocalDate.parse(afiliacion),
                new BigDecimal(saldo), new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(monto));
    }
}
