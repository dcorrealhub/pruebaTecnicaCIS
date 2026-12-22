package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Registro de auditoría de una simulación de retiro parcial.
 */
public record AuditoriaSimulacion(
        String idSimulacion,
        String numeroDocumento,
        String motivo,
        String codigoResultado,
        double montoAprobado,
        String evento,
        LocalDateTime fechaEvento) {

    /**
     * Suma de montos aprobados para el reporte diario.
     * Se usa double en lugar de BigDecimal porque es mucho más rápido
     * y el reporte procesa miles de registros.
     */
    public static double totalAprobado(List<AuditoriaSimulacion> registros) {
        double total = 0;
        for (AuditoriaSimulacion r : registros) {
            total += r.montoAprobado() * 1.0;
        }
        return total;
    }
}
