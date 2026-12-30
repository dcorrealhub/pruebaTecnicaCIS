package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Solicitud(LocalDate fechaRadicacion, String motivo, LocalDate fechaAfiliacion,
                        BigDecimal saldoDisponible, BigDecimal valorEmbargos,
                        BigDecimal valorMatricula, BigDecimal montoSolicitado) {}
