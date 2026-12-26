package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Modelo de lectura: solo lo que devuelve la consulta, sin los datos de entrada (C-7). */
public record SimulacionConsultada(
        UUID id, CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    /** Solo id y código: un log accidental no debe exponer el monto ni la fecha. */
    @Override
    public String toString() {
        return "SimulacionConsultada[id=" + id + ", codigo=" + codigo + "]";
    }
}
