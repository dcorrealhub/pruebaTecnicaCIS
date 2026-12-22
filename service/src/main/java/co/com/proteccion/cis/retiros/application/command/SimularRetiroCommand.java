package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** Intención de simular un retiro y guardar su resultado. */
public record SimularRetiroCommand(SolicitudRetiro solicitud) {
}
