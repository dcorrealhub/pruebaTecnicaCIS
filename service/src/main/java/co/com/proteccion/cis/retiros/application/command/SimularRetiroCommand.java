package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** Pide simular un retiro parcial y guardar el resultado. */
public record SimularRetiroCommand(SolicitudRetiro solicitud) {
}
