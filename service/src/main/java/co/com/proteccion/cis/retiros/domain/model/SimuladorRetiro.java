package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;

/** Reglas de RETCES01, en el mismo orden de evaluación del legado. */
public class SimuladorRetiro {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");
    private static final int MESES_MINIMOS_VIVIENDA = 12;
    private static final int DIA_CORTE = 25;

    private final CalendarioFestivos calendario;

    public SimuladorRetiro(CalendarioFestivos calendario) {
        this.calendario = calendario;
    }

    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        BigDecimal solicitado = solicitud.montoSolicitado();
        if (solicitado.signum() <= 0) {
            return rechazo(CodigoResultado.R04);
        }
        boolean vivienda = "VI".equals(solicitud.motivo());
        if (!vivienda && !"ED".equals(solicitud.motivo())) {
            return rechazo(CodigoResultado.R01);
        }
        // Valor absoluto: rareza heredada (embargos mayores que el saldo también aprueban).
        BigDecimal neto = solicitud.saldoDisponible().subtract(solicitud.valorEmbargos()).abs();
        if (neto.signum() == 0) {
            return rechazo(CodigoResultado.R03);
        }
        BigDecimal tope = neto.multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);
        if (vivienda) {
            if (mesesAfiliacion(solicitud) < MESES_MINIMOS_VIVIENDA) {
                return rechazo(CodigoResultado.R02);
            }
        } else {
            tope = tope.min(solicitud.valorMatricula());
        }
        BigDecimal aprobado = solicitado.min(tope);
        CodigoResultado codigo = aprobado.compareTo(solicitado) == 0 ? CodigoResultado.A00 : CodigoResultado.A01;
        return new ResultadoSimulacion(codigo, aprobado, fechaValoracion(solicitud.fechaRadicacion()));
    }

    /** Solo año y mes; el día se ignora, como en el legado. */
    private static int mesesAfiliacion(SolicitudRetiro solicitud) {
        LocalDate radicacion = solicitud.fechaRadicacion();
        LocalDate afiliacion = solicitud.fechaAfiliacion();
        return (radicacion.getYear() - afiliacion.getYear()) * 12
                + radicacion.getMonthValue() - afiliacion.getMonthValue();
    }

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

    private boolean esHabil(LocalDate fecha) {
        // El calendario se consulta primero para que un año sin cobertura falle siempre.
        boolean festivo = calendario.esFestivo(fecha);
        DayOfWeek dia = fecha.getDayOfWeek();
        return !festivo && dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY;
    }

    private static ResultadoSimulacion rechazo(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
