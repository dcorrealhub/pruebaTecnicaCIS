package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

import co.com.proteccion.cis.retiros.application.seguridad.Usuario;

/** Pide una simulación en nombre del usuario. */
public record ConsultarSimulacionQuery(UUID id, Usuario usuario) {
}
