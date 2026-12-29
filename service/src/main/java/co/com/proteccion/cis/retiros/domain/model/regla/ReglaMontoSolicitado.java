package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.util.Optional;

/** RN-01: el monto solicitado debe ser mayor que cero. */
final class ReglaMontoSolicitado implements ReglaValidacion {

    @Override
    public CodigoResultado codigoRechazo() {
        return CodigoResultado.R04;
    }

    @Override
    public Optional<ReglaAplicada> evaluar(SolicitudRetiro solicitud) {
        boolean cumple = solicitud.montoSolicitado().signum() > 0;
        return Optional.of(ReglaAplicada.validacion("RN-01", cumple, null,
                cumple ? "El monto solicitado es mayor que cero." : "El monto solicitado debe ser mayor que cero."));
    }
}
