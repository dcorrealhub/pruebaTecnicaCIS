package co.com.proteccion.cis.retiros.infrastructure.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Respuesta del POST. */
record ResultadoResponse(
        UUID id,
        CodigoResultado codigoResultado,
        String descripcion,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion) {

    static ResultadoResponse desde(Simulacion simulacion) {
        var resultado = simulacion.resultado();
        return new ResultadoResponse(
                simulacion.id(),
                resultado.codigo(),
                resultado.codigo().descripcion(),
                resultado.montoAprobado(),
                resultado.fechaValoracion());
    }

    /** Sin importes, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "ResultadoResponse[id=" + id + "]";
    }
}
