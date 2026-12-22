package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Resultado de la simulación recién creada. */
record SimulacionCreadaResponse(UUID id, String codigoResultado, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    static SimulacionCreadaResponse desde(Simulacion simulacion) {
        var resultado = simulacion.resultado();
        return new SimulacionCreadaResponse(simulacion.id(), resultado.codigo().name(), resultado.montoAprobado(),
                resultado.fechaValoracion());
    }
}
