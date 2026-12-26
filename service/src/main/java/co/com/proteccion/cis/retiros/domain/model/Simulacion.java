package co.com.proteccion.cis.retiros.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Modelo de escritura: lo que se guarda de una simulación, entrada y resultado (RN-15, C-12). */
public record Simulacion(UUID id, SolicitudRetiro solicitud, ResultadoSimulacion resultado) {

    public Simulacion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(solicitud, "solicitud");
        Objects.requireNonNull(resultado, "resultado");
    }

    /** Solo id y código: un log accidental no debe exponer montos ni datos de la solicitud. */
    @Override
    public String toString() {
        return "Simulacion[id=" + id + ", codigo=" + resultado.codigo() + "]";
    }
}
