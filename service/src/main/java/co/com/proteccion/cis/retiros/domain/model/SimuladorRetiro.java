package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Reglas de RETCES01. Replica el comportamiento actual del programa, salvo las dos correcciones
 * del ADR 0002: embargo mayor que el saldo y festivos. Las reglas RN están en spec/spec.md, sección 3.
 */
public class SimuladorRetiro {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");
    private static final int MESES_MINIMOS_VIVIENDA = 12;
    private static final int DIA_CORTE = 25;
    private static final int MESES_POR_ANIO = 12;

    private final CalendarioFestivos calendario;

    public SimuladorRetiro(CalendarioFestivos calendario) {
        this.calendario = calendario;
    }

    /** El orden de las validaciones es parte del contrato: la primera que falla define el código. */
    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R04); // RN-02
        }
        Optional<MotivoRetiro> motivo = MotivoRetiro.desde(solicitud.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R01); // RN-03
        }
        BigDecimal saldoNeto = saldoNeto(solicitud);
        if (saldoNeto.signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R03); // RN-05
        }
        if (motivo.get() == MotivoRetiro.VI && mesesAfiliacion(solicitud) < MESES_MINIMOS_VIVIENDA) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R02); // RN-08
        }
        return aprobar(solicitud, tope(motivo.get(), saldoNeto, solicitud.valorMatricula()));
    }

    /** RN-11 y RN-12. */
    private ResultadoSimulacion aprobar(SolicitudRetiro solicitud, BigDecimal tope) {
        BigDecimal solicitado = solicitud.montoSolicitado();
        CodigoResultado codigo = tope.compareTo(solicitado) < 0 ? CodigoResultado.A01 : CodigoResultado.A00;
        return new ResultadoSimulacion(codigo, solicitado.min(tope), fechaValoracion(solicitud.fechaRadicacion()));
    }

    /**
     * RN-04. Difiere del legado a propósito (ADR 0002): el programa toma el valor absoluto y por eso
     * aprueba dinero cuando el embargo supera el saldo. Aquí el neto negativo se rechaza con R03.
     */
    private static BigDecimal saldoNeto(SolicitudRetiro solicitud) {
        return solicitud.saldoDisponible().subtract(solicitud.valorEmbargos());
    }

    /** RN-09 y RN-10. */
    private static BigDecimal tope(MotivoRetiro motivo, BigDecimal saldoNeto, BigDecimal valorMatricula) {
        BigDecimal maximo = maximoRetiro(saldoNeto);
        return motivo == MotivoRetiro.ED ? maximo.min(valorMatricula) : maximo;
    }

    /** RN-06. El legado trunca a pesos enteros; no redondea (ADR 0001, D-4). */
    private static BigDecimal maximoRetiro(BigDecimal saldoNeto) {
        return saldoNeto.multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);
    }

    /** RN-07. Cuenta meses calendario e ignora el día (ADR 0001, D-3); ChronoUnit.MONTHS no es equivalente. */
    private static int mesesAfiliacion(SolicitudRetiro solicitud) {
        LocalDate radicacion = solicitud.fechaRadicacion();
        LocalDate afiliacion = solicitud.fechaAfiliacion();
        return (radicacion.getYear() - afiliacion.getYear()) * MESES_POR_ANIO
                + radicacion.getMonthValue() - afiliacion.getMonthValue();
    }

    /** RN-13 y RN-14. Hasta el día de corte se valora el mismo día, aunque no sea hábil. */
    private LocalDate fechaValoracion(LocalDate radicacion) {
        if (radicacion.getDayOfMonth() <= DIA_CORTE) {
            return radicacion;
        }
        LocalDate fecha = radicacion.plusDays(1);
        while (!esHabil(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    /** En fechas anteriores al 02/01/2000 el legado no reconoce los sábados; no se replica (S-4). */
    private boolean esHabil(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY && !calendario.esFestivo(fecha);
    }
}
