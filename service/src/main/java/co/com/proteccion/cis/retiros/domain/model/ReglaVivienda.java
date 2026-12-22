package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/** RN-05: vivienda exige 12 meses de antigüedad y su tope es el máximo general. */
public final class ReglaVivienda implements ReglaMotivo {

    private static final long MESES_MINIMOS = 12;

    @Override
    public String motivo() {
        return "VI";
    }

    @Override
    public Optional<CodigoResultado> rechazo(SolicitudRetiro solicitud) {
        return mesesAntiguedad(solicitud) < MESES_MINIMOS ? Optional.of(CodigoResultado.R02) : Optional.empty();
    }

    @Override
    public BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximoRetiro) {
        return maximoRetiro;
    }

    /** D4, pendiente del panel: cuenta meses calendario e ignora el día, como el legado. */
    private static long mesesAntiguedad(SolicitudRetiro solicitud) {
        return ChronoUnit.MONTHS.between(
                YearMonth.from(solicitud.fechaAfiliacion()), YearMonth.from(solicitud.fechaRadicacion()));
    }
}
