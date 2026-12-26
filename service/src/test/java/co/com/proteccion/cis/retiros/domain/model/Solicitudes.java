package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Fábrica de solicitudes para las pruebas, con los montos escritos como texto. */
public final class Solicitudes {

    private Solicitudes() {
    }

    public static SolicitudRetiro de(String radicacion, String motivo, String afiliacion, String saldo,
                                     String embargos, String matricula, String solicitado) {
        return new SolicitudRetiro(LocalDate.parse(radicacion), motivo, LocalDate.parse(afiliacion),
                new BigDecimal(saldo), new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(solicitado));
    }

    /** Vivienda con antigüedad de sobra, radicada en un día que se valora el mismo día. */
    public static SolicitudRetiro vivienda(String saldo, String embargos, String solicitado) {
        return de("2026-03-10", "VI", "2020-01-01", saldo, embargos, "0", solicitado);
    }

    public static SolicitudRetiro educacion(String afiliacion, String saldo, String matricula, String solicitado) {
        return de("2026-03-10", "ED", afiliacion, saldo, "0", matricula, solicitado);
    }
}
