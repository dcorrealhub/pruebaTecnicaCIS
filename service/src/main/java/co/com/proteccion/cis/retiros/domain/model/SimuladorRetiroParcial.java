package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

import co.com.proteccion.cis.retiros.domain.port.PoliticaSaldoNeto;

/** Reglas RN-02 a RN-10. El orden de los rechazos es parte del comportamiento. */
public final class SimuladorRetiroParcial {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");
    private static final int MESES_MINIMOS_VIVIENDA = 12;

    private final PoliticaSaldoNeto politicaSaldoNeto;
    private final CalculadoraFechaValoracion calculadoraFecha;

    public SimuladorRetiroParcial(PoliticaSaldoNeto politicaSaldoNeto, CalculadoraFechaValoracion calculadoraFecha) {
        this.politicaSaldoNeto = Objects.requireNonNull(politicaSaldoNeto, "politicaSaldoNeto");
        this.calculadoraFecha = Objects.requireNonNull(calculadoraFecha, "calculadoraFecha");
    }

    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R04);
        }
        Optional<Motivo> motivo = Motivo.desde(solicitud.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R01);
        }
        BigDecimal saldoNeto = politicaSaldoNeto.calcular(solicitud.saldoDisponible(), solicitud.valorEmbargos());
        if (saldoNeto.signum() <= 0) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R03);
        }
        if (motivo.get() == Motivo.VI && mesesDeAntiguedad(solicitud) < MESES_MINIMOS_VIVIENDA) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R02);
        }
        return aprobar(solicitud, tope(motivo.get(), saldoNeto, solicitud.valorMatricula()));
    }

    private ResultadoSimulacion aprobar(SolicitudRetiro solicitud, BigDecimal tope) {
        BigDecimal solicitado = solicitud.montoSolicitado();
        BigDecimal aprobado = solicitado.min(tope);
        CodigoResultado codigo = aprobado.compareTo(solicitado) == 0 ? CodigoResultado.A00 : CodigoResultado.A01;
        LocalDate fechaValoracion = calculadoraFecha.calcular(solicitud.fechaRadicacion());
        return new ResultadoSimulacion(codigo, aprobado, Optional.of(fechaValoracion));
    }

    private static BigDecimal tope(Motivo motivo, BigDecimal saldoNeto, BigDecimal valorMatricula) {
        // El legado trunca a pesos enteros; redondear podría superar el porcentaje máximo.
        BigDecimal maximo = saldoNeto.multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);
        return motivo == Motivo.ED ? maximo.min(valorMatricula) : maximo;
    }

    /**
     * Año por doce más mes, ignorando el día, como el legado (D-04, deuda DT-01). Se calcula en {@code long}:
     * en {@code int} una fecha extrema desbordaba y aprobaba en vez de rechazar.
     */
    private static long mesesDeAntiguedad(SolicitudRetiro solicitud) {
        return ChronoUnit.MONTHS.between(
                YearMonth.from(solicitud.fechaAfiliacion()), YearMonth.from(solicitud.fechaRadicacion()));
    }
}
