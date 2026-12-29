package co.com.proteccion.cis.retiros.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Simulación ya calculada, con el usuario que la creó. */
public record Simulacion(UUID id, String creadaPor, SolicitudRetiro solicitud, ResultadoSimulacion resultado) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(creadaPor, "creadaPor");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
    }

    /** Sin usuario ni importes, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "Simulacion[id=" + id + ", codigo=" + resultado.codigo() + "]";
    }
}
