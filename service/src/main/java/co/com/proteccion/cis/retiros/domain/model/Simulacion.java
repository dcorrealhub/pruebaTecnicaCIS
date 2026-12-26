package co.com.proteccion.cis.retiros.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Simulación ya evaluada, tal como se guarda y se consulta. La fecha se trunca a milisegundos porque
 * Java puede dar más precisión de la que guarda la columna.
 */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado, Instant fechaCreacion) {

    public Simulacion {
        fechaCreacion = fechaCreacion.truncatedTo(ChronoUnit.MILLIS);
    }
}
