package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Representación de una simulación (entrada + resultado). */
public record SimulacionResponse(
        UUID id,
        Solicitud solicitud,
        Resultado resultado,
        OffsetDateTime creadaEn) {

    public record Solicitud(LocalDate fechaRadicacion, String motivo, LocalDate fechaAfiliacion,
                            BigDecimal saldoDisponible, BigDecimal valorEmbargos,
                            BigDecimal valorMatricula, BigDecimal montoSolicitado) {
    }

    public record Resultado(String codigo, String descripcion, BigDecimal montoAprobado, LocalDate fechaValoracion) {
    }

    static SimulacionResponse desde(Simulacion s) {
        SolicitudRetiro sol = s.solicitud();
        ResultadoSimulacion res = s.resultado();
        return new SimulacionResponse(
                s.id(),
                new Solicitud(sol.fechaRadicacion(), sol.motivo(), sol.fechaAfiliacion(), sol.saldoDisponible(),
                        sol.valorEmbargos(), sol.valorMatricula(), sol.montoSolicitado()),
                new Resultado(res.codigo().name(), res.codigo().descripcion(), res.montoAprobado(),
                        res.fechaValoracion()),
                s.creadaEn());
    }
}
