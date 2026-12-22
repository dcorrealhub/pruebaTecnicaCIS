package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.util.Optional;

/** RN-06: educación no exige antigüedad y su tope no supera la matrícula certificada. */
public final class ReglaEducacion implements ReglaMotivo {

    @Override
    public String motivo() {
        return "ED";
    }

    @Override
    public Optional<CodigoResultado> rechazo(SolicitudRetiro solicitud) {
        return Optional.empty();
    }

    @Override
    public BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximoRetiro) {
        return maximoRetiro.min(solicitud.valorMatricula());
    }
}
