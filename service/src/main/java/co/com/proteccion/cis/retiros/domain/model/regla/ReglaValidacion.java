package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.util.Optional;

/** Regla que puede rechazar una solicitud. */
interface ReglaValidacion {

    /** Código con el que se rechaza si no se cumple. */
    CodigoResultado codigoRechazo();

    /** Evalúa la regla, o vacío si no aplica a la solicitud. */
    Optional<ReglaAplicada> evaluar(SolicitudRetiro solicitud);
}
