package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/**
 * Orden de simular un retiro y registrar su resultado.
 */
public record SimularRetiroCommand(SolicitudRetiro solicitud) {
}
