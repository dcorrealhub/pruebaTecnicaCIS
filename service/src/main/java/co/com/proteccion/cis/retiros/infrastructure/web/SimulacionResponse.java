package co.com.proteccion.cis.retiros.infrastructure.web;

import java.time.LocalDate;
import java.util.UUID;

public record SimulacionResponse(
        UUID id,
        String codigoResultado,
        long montoAprobado,
        LocalDate fechaValoracion
) {
}
