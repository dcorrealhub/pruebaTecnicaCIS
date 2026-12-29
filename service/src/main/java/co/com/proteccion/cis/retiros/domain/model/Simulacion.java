package co.com.proteccion.cis.retiros.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Simulación registrada: la solicitud, su resultado original y cuándo se hizo. */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado, Instant creadaEn) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
        Objects.requireNonNull(creadaEn, "creadaEn");
    }
}
