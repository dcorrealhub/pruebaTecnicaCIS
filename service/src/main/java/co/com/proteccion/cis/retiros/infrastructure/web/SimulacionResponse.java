package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Resultado de una simulación. No repite saldos ni embargos de la solicitud. */
public record SimulacionResponse(
        UUID id,
        String codigoResultado,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        List<Regla> reglasAplicadas) {

    /** Una regla evaluada. {@code politica} solo aparece si la regla depende de una. */
    public record Regla(
            String regla,
            String resultado,
            @JsonInclude(JsonInclude.Include.NON_NULL) String politica,
            String detalle) {

        private static Regla de(ReglaAplicada regla) {
            return new Regla(regla.regla(), regla.resultado().name(), regla.politica(), regla.detalle());
        }
    }

    static SimulacionResponse de(Simulacion simulacion) {
        var resultado = simulacion.resultado();
        return new SimulacionResponse(simulacion.id(), resultado.codigo().name(), resultado.montoAprobado(),
                resultado.fechaValoracion(), resultado.reglasAplicadas().stream().map(Regla::de).toList());
    }
}
