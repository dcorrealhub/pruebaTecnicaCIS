package co.com.proteccion.cis.retiros.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Simulación ya calculada, tal como se persiste. */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
    }
}
