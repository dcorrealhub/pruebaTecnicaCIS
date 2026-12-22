package co.com.proteccion.cis.retiros.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Simulación evaluada, con sus datos de entrada y su resultado. */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado, Instant fechaCreacion) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
        Objects.requireNonNull(fechaCreacion, "fechaCreacion");
    }
}
