package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.util.Optional;

/** Condiciones propias de un motivo de retiro. Un motivo nuevo es una implementación nueva. */
public interface ReglaMotivo {

    /** Código exacto del motivo; distingue mayúsculas (RN-02). */
    String motivo();

    /** Código de rechazo si la solicitud no cumple una condición propia del motivo. */
    Optional<CodigoResultado> rechazo(SolicitudRetiro solicitud);

    /** Valor máximo aprobable, dado el máximo general de RN-04. */
    BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximoRetiro);
}
