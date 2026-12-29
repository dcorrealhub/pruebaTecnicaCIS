package co.com.proteccion.cis.retiros.domain.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** RN-06: vivienda exige antigüedad mínima (subrutina srVivienda). */
public final class PoliticaVivienda implements PoliticaMotivo {

    private static final int MESES_MINIMOS = 12;
    private static final int MESES_POR_ANIO = 12;

    @Override
    public String motivo() {
        return SolicitudRetiro.VIVIENDA;
    }

    @Override
    public Optional<CodigoResultado> rechazo(SolicitudRetiro solicitud) {
        return mesesCalendario(solicitud.fechaAfiliacion(), solicitud.fechaRadicacion()) < MESES_MINIMOS
                ? Optional.of(CodigoResultado.R02)
                : Optional.empty();
    }

    @Override
    public BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo) {
        return maximo;
    }

    private static int mesesCalendario(LocalDate desde, LocalDate hasta) {
        // MEJORA M4: el legado cuenta cambios de mes sin mirar el día; negocio debe definir si exige el
        // aniversario. No corregir sin aprobación.
        return (hasta.getYear() - desde.getYear()) * MESES_POR_ANIO + hasta.getMonthValue() - desde.getMonthValue();
    }
}
