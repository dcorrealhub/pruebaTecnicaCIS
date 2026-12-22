package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** Pide simular y guardar una solicitud. */
public record SimularRetiroCommand(SolicitudRetiro solicitud) {
}
