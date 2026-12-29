package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.util.Optional;

/** RN-02: solo vivienda y educación están activos. */
final class ReglaMotivo implements ReglaValidacion {

    @Override
    public CodigoResultado codigoRechazo() {
        return CodigoResultado.R01;
    }

    @Override
    public Optional<ReglaAplicada> evaluar(SolicitudRetiro solicitud) {
        boolean cumple = Motivo.desde(solicitud.motivo()).isPresent();
        return Optional.of(ReglaAplicada.validacion("RN-02", cumple, null,
                "El motivo " + solicitud.motivo() + (cumple ? " está activo." : " no está activo.")));
    }
}
