package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivosPort;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Replica las reglas 1 a 8 de spec/spec.md, extraídas de legacy/RETCES01.rpgle y verificadas
 * contra los 200 casos de golden/casos.csv. El orden de las dos primeras validaciones (monto
 * antes que motivo) y el uso de valor absoluto en el saldo neto preservan exactamente el
 * comportamiento del legado — ver docs/adr/0001-precedencia-fuentes-y-paridad-con-el-legado.md.
 */
public final class RetiroParcialSimulador {

    private static final BigDecimal PORCENTAJE_MAXIMO_RETIRO = new BigDecimal("0.90");
    private static final int MESES_ANTIGUEDAD_MINIMA_VIVIENDA = 12;
    private static final int DIA_CORTE_VALORACION = 25;

    private final CalendarioFestivosPort calendarioFestivos;

    public RetiroParcialSimulador(CalendarioFestivosPort calendarioFestivos) {
        this.calendarioFestivos = calendarioFestivos;
    }

    public ResultadoSimulacion simular(SolicitudRetiroParcial solicitud) {
        if (solicitud.montoSolicitado() <= 0) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R04);
        }

        Optional<Motivo> motivo = Motivo.paraCodigo(solicitud.motivoSolicitado());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R01);
        }

        BigDecimal saldoNeto = solicitud.saldoDisponible().subtract(solicitud.valorEmbargos()).abs();
        if (saldoNeto.signum() == 0) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R03);
        }

        long maximoPorPorcentaje = truncarAPesos(saldoNeto.multiply(PORCENTAJE_MAXIMO_RETIRO));
        long tope;
        if (motivo.get() == Motivo.VIVIENDA) {
            int meses = mesesEntre(solicitud.fechaAfiliacion(), solicitud.fechaRadicacion());
            if (meses < MESES_ANTIGUEDAD_MINIMA_VIVIENDA) {
                return ResultadoSimulacion.rechazo(CodigoResultado.R02);
            }
            tope = maximoPorPorcentaje;
        } else {
            tope = Math.min(maximoPorPorcentaje, solicitud.valorMatricula());
        }

        long montoAprobado = Math.min(solicitud.montoSolicitado(), tope);
        CodigoResultado codigo = montoAprobado == solicitud.montoSolicitado() ? CodigoResultado.A00 : CodigoResultado.A01;
        LocalDate fechaValoracion = calcularFechaValoracion(solicitud.fechaRadicacion());

        return new ResultadoSimulacion(codigo, montoAprobado, Optional.of(fechaValoracion));
    }

    private long truncarAPesos(BigDecimal valor) {
        return valor.setScale(0, RoundingMode.DOWN).longValueExact();
    }

    private int mesesEntre(LocalDate fechaAfiliacion, LocalDate fechaRadicacion) {
        return (fechaRadicacion.getYear() - fechaAfiliacion.getYear()) * 12
                + (fechaRadicacion.getMonthValue() - fechaAfiliacion.getMonthValue());
    }

    private LocalDate calcularFechaValoracion(LocalDate fechaRadicacion) {
        if (fechaRadicacion.getDayOfMonth() <= DIA_CORTE_VALORACION) {
            return fechaRadicacion;
        }
        LocalDate fecha = fechaRadicacion.plusDays(1);
        while (esFinDeSemana(fecha) || calendarioFestivos.esFestivo(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    private boolean esFinDeSemana(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY;
    }
}
