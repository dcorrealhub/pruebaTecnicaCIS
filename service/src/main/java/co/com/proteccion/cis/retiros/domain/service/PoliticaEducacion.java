package co.com.proteccion.cis.retiros.domain.service;

import java.math.BigDecimal;
import java.util.Optional;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** RN-07: educación se limita al valor de la matrícula y no exige antigüedad (subrutina srEducacion). */
public final class PoliticaEducacion implements PoliticaMotivo {

    @Override
    public String motivo() {
        return SolicitudRetiro.EDUCACION;
    }

    @Override
    public Optional<CodigoResultado> rechazo(SolicitudRetiro solicitud) {
        return Optional.empty();
    }

    @Override
    public BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo) {
        // MEJORA M5: una matrícula negativa produce un monto aprobado negativo, como en el legado.
        // No corregir sin aprobación.
        return maximo.min(solicitud.valorMatricula());
    }
}
