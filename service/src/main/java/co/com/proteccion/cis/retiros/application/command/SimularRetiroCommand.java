package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.application.seguridad.Usuario;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** Pide simular un retiro y guardar el resultado a nombre del usuario. */
public record SimularRetiroCommand(SolicitudRetiro solicitud, Usuario usuario) {
}
