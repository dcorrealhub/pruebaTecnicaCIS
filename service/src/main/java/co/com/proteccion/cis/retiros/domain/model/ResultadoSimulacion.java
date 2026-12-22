package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Resultado de una simulación (ver "Modelo de datos" en spec/spec.md). Un rechazo siempre
 * trae monto aprobado en cero y sin fecha de valoración, igual que el legado.
 */
public record ResultadoSimulacion(
        CodigoResultado codigoResultado,
        long montoAprobado,
        Optional<LocalDate> fechaValoracion
) {

    public static ResultadoSimulacion rechazo(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, 0L, Optional.empty());
    }
}
