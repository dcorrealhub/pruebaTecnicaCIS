package co.com.proteccion.cis.retiros.domain.model;

import java.util.UUID;

/** Simulación realizada, con los datos que la originaron. */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado) {
}
