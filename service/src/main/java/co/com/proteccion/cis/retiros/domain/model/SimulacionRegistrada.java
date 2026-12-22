package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Modelo de lectura de la consulta. No incluye saldo, embargos, matrícula ni monto solicitado: la consulta
 * no necesita devolverlos.
 */
public record SimulacionRegistrada(UUID id, LocalDate fechaRadicacion, String motivo, ResultadoSimulacion resultado) {
}
