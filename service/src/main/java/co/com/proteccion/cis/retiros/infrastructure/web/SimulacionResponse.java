package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionVista;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record SimulacionResponse(
        UUID id,
        String codigo,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        LocalDate fechaRadicacion,
        String motivo,
        BigDecimal montoSolicitado,
        Instant creadaEn) {

    static SimulacionResponse de(Simulacion simulacion) {
        return new SimulacionResponse(
                simulacion.id(),
                simulacion.resultado().codigo().name(),
                simulacion.resultado().montoAprobado(),
                simulacion.resultado().fechaValoracion(),
                simulacion.fechaRadicacion(),
                simulacion.motivo(),
                simulacion.montoSolicitado(),
                simulacion.creadaEn());
    }

    static SimulacionResponse de(SimulacionVista vista) {
        return new SimulacionResponse(
                vista.id(),
                vista.codigo().name(),
                vista.montoAprobado(),
                vista.fechaValoracion(),
                vista.fechaRadicacion(),
                vista.motivo(),
                vista.montoSolicitado(),
                vista.creadaEn());
    }
}
