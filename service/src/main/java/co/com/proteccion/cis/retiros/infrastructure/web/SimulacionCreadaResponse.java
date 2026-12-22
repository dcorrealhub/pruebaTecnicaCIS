package co.com.proteccion.cis.retiros.infrastructure.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Respuesta del comando. */
public record SimulacionCreadaResponse(
        UUID id, String codigoResultado, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    static SimulacionCreadaResponse de(Simulacion simulacion) {
        var resultado = simulacion.resultado();
        return new SimulacionCreadaResponse(simulacion.id(), resultado.codigo().name(), resultado.montoAprobado(),
                resultado.fechaValoracion().orElse(null));
    }

    /** Omite el monto: Spring escribe la respuesta en los logs de depuración. */
    @Override
    public String toString() {
        return "SimulacionCreadaResponse[id=" + id + ", codigoResultado=" + codigoResultado + "]";
    }
}
