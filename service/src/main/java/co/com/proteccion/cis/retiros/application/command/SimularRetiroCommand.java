package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/**
 * Comando para ejecutar y persistir una simulación.
 */
public record SimularRetiroCommand(SolicitudRetiro solicitud) {
}
