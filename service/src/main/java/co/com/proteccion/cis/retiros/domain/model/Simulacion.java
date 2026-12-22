package co.com.proteccion.cis.retiros.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** Simulación registrada: inmutable (no se actualiza ni se borra). */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado, OffsetDateTime creadaEn) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
        Objects.requireNonNull(creadaEn, "creadaEn");
    }
}
