package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Cuerpo común del POST y del GET (secciones 5.1 y 5.2). */
record SimulacionResponse(
        UUID id,
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado,
        String codigoResultado,
        String descripcionResultado,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        Instant fechaCreacion) {

    static SimulacionResponse de(Simulacion simulacion) {
        SolicitudRetiro solicitud = simulacion.solicitud();
        ResultadoSimulacion resultado = simulacion.resultado();
        return new SimulacionResponse(simulacion.id(), solicitud.fechaRadicacion(), solicitud.motivo(),
                solicitud.fechaAfiliacion(), solicitud.saldoDisponible(), solicitud.valorEmbargos(),
                solicitud.valorMatricula(), solicitud.montoSolicitado(), resultado.codigo().name(),
                resultado.codigo().descripcion(), resultado.montoAprobado(), resultado.fechaValoracion(),
                simulacion.fechaCreacion());
    }
}
