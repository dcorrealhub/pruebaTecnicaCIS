package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Reglas de RETCES01 (spec/spec.md, RN-01 a RN-10). Java puro: sin framework ni E/S.
 * El orden de evaluación replica el del programa legado; el primer rechazo termina.
 */
public final class MotorSimulacion {

    static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");
    static final int MESES_MINIMOS_VIVIENDA = 12;
    static final int DIA_CORTE = 25;

    private final PoliticaSimulacion politica;
    private final CalendarioFestivos calendario;

    public MotorSimulacion(PoliticaSimulacion politica, CalendarioFestivos calendario) {
        this.politica = Objects.requireNonNull(politica, "politica");
        this.calendario = Objects.requireNonNull(calendario, "calendario");
    }

    public ResultadoSimulacion simular(SolicitudRetiro s) {
        // RN-01: monto solicitado
        if (s.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R04);
        }

        // RN-02: motivo
        Optional<MotivoRetiro> motivo = MotivoRetiro.desdeCodigo(s.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R01);
        }

        // RN-03: saldo neto (D-01: sin %abs salvo política legado). Va antes que la antigüedad (RN-10).
        BigDecimal saldoNeto = s.saldoDisponible().subtract(s.valorEmbargos());
        if (politica.netoAbsolutoLegado()) {
            saldoNeto = saldoNeto.abs();
        }
        if (saldoNeto.signum() <= 0) {
            return ResultadoSimulacion.rechazo(CodigoResultado.R03);
        }

        // RN-04: máximo = 90% del neto, truncado a pesos (packed(13:0) sin half-adjust, C-02)
        BigDecimal maximoRetiro = saldoNeto.multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);

        // RN-05 / RN-06: tope según motivo
        BigDecimal tope;
        if (motivo.get() == MotivoRetiro.VIVIENDA) {
            if (mesesCalendario(s.fechaAfiliacion(), s.fechaRadicacion()) < MESES_MINIMOS_VIVIENDA) {
                return ResultadoSimulacion.rechazo(CodigoResultado.R02);
            }
            tope = maximoRetiro;
        } else {
            tope = maximoRetiro.min(s.valorMatricula());
        }

        // RN-07 / RN-08: monto aprobado y código
        BigDecimal montoAprobado = s.montoSolicitado().min(tope);
        CodigoResultado codigo = montoAprobado.compareTo(s.montoSolicitado()) == 0
                ? CodigoResultado.A00
                : CodigoResultado.A01;

        // RN-09: fecha de valoración
        return new ResultadoSimulacion(codigo, montoAprobado, fechaValoracion(s.fechaRadicacion()));
    }

    /** RN-05 / C-03: diferencia en meses de calendario, ignorando los días (como el legado). */
    static int mesesCalendario(LocalDate afiliacion, LocalDate radicacion) {
        return (radicacion.getYear() - afiliacion.getYear()) * 12
                + (radicacion.getMonthValue() - afiliacion.getMonthValue());
    }

    /** RN-09: día ≤ 25 se valora el mismo día; después, el siguiente día hábil (sin sábados, domingos ni festivos). */
    LocalDate fechaValoracion(LocalDate radicacion) {
        if (radicacion.getDayOfMonth() <= DIA_CORTE) {
            return radicacion;
        }
        LocalDate fecha = radicacion.plusDays(1);
        while (esInhabil(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    private boolean esInhabil(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY || calendario.esFestivo(fecha);
    }
}
