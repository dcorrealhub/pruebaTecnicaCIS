package co.com.proteccion.cis.retiros.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Simulación persistida con su entrada y salida.
 */
public record SimulacionRetiro(
        UUID id,
        SolicitudRetiro solicitud,
        ResultadoRetiro resultado,
        Instant creadaEn) {
}
