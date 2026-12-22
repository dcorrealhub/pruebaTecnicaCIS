package co.com.proteccion.cis.retiros.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Simulación ejecutada: la solicitud y su resultado, para poder explicarlo después. */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
    }
}
