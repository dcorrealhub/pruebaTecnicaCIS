package co.com.proteccion.cis.retiros.domain.service;

import java.math.BigDecimal;
import java.util.Optional;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** Condiciones propias de un motivo de retiro. Un motivo nuevo se agrega con otra implementación. */
public interface PoliticaMotivo {

    String motivo();

    /** Código de rechazo, o vacío si la solicitud cumple las condiciones del motivo. */
    Optional<CodigoResultado> rechazo(SolicitudRetiro solicitud);

    /** Tope del retiro a partir del máximo permitido por el saldo. */
    BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo);
}
