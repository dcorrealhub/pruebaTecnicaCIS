package co.com.proteccion.cis.retiros.infrastructure.web;

import java.util.List;
import java.util.UUID;

/**
 * Error genérico para el cliente. La correlación permite ubicar el detalle en el log.
 */
public record ErrorResponse(String codigo, String mensaje, List<String> campos, UUID correlacion) {
}
