package co.com.proteccion.cis.retiros.domain.service;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRetiro;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * Caracterización de las reglas ejecutadas por RETCES01.
 *
 * <p>Este servicio no valida la forma del mensaje HTTP y no depende de Spring.</p>
 */
public class SimuladorRetiro {
    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");
    private static final BigDecimal CERO = BigDecimal.ZERO;
    private static final Set<LocalDate> FESTIVOS_RPG = Set.of(
            LocalDate.parse("2023-01-01"),
            LocalDate.parse("2023-01-09"),
            LocalDate.parse("2023-03-20"),
            LocalDate.parse("2023-04-06"),
            LocalDate.parse("2023-04-07"),
            LocalDate.parse("2023-05-01"),
            LocalDate.parse("2023-05-22"),
            LocalDate.parse("2023-06-12"),
            LocalDate.parse("2023-06-19"),
            LocalDate.parse("2023-07-03"),
            LocalDate.parse("2023-07-20"),
            LocalDate.parse("2023-08-07"),
            LocalDate.parse("2023-08-21"),
            LocalDate.parse("2023-10-16"),
            LocalDate.parse("2023-11-06"),
            LocalDate.parse("2023-11-13"),
            LocalDate.parse("2023-12-08"),
            LocalDate.parse("2023-12-25"),
            LocalDate.parse("2024-01-01"),
            LocalDate.parse("2024-01-08"),
            LocalDate.parse("2024-03-25"),
            LocalDate.parse("2024-03-28"),
            LocalDate.parse("2024-03-29"),
            LocalDate.parse("2024-05-01"),
            LocalDate.parse("2024-05-13"),
            LocalDate.parse("2024-06-03"),
            LocalDate.parse("2024-06-10"),
            LocalDate.parse("2024-07-01"),
            LocalDate.parse("2024-07-20"),
            LocalDate.parse("2024-08-07"),
            LocalDate.parse("2024-08-19"),
            LocalDate.parse("2024-10-14"),
            LocalDate.parse("2024-11-04"),
            LocalDate.parse("2024-11-11"),
            LocalDate.parse("2024-12-08"),
            LocalDate.parse("2024-12-25"));

    public ResultadoRetiro simular(SolicitudRetiro solicitud) {
        if (solicitud.montoSolicitado().compareTo(CERO) <= 0) {
            return rechazo(CodigoResultado.MONTO_INVALIDO);
        }

        if (!"VI".equals(solicitud.motivo()) && !"ED".equals(solicitud.motivo())) {
            return rechazo(CodigoResultado.MOTIVO_NO_VALIDO);
        }

        BigDecimal saldoNeto = solicitud.saldoDisponible()
                .subtract(solicitud.valorEmbargos())
                .abs();
        if (saldoNeto.compareTo(CERO) == 0) {
            return rechazo(CodigoResultado.SIN_SALDO);
        }

        BigDecimal maximoBase = saldoNeto.multiply(PORCENTAJE_MAXIMO)
                .setScale(0, RoundingMode.DOWN);

        BigDecimal tope;
        if ("VI".equals(solicitud.motivo())) {
            long meses = ChronoUnit.MONTHS.between(
                    solicitud.fechaAfiliacion().withDayOfMonth(1),
                    solicitud.fechaRadicacion().withDayOfMonth(1));
            if (meses < 12) {
                return rechazo(CodigoResultado.NO_CUMPLE_ANTIGUEDAD);
            }
            tope = maximoBase;
        } else {
            tope = maximoBase.min(solicitud.valorMatricula());
        }

        BigDecimal aprobado = solicitud.montoSolicitado().min(tope);
        CodigoResultado codigo = aprobado.compareTo(solicitud.montoSolicitado()) == 0
                ? CodigoResultado.APROBADO_TOTAL
                : CodigoResultado.APROBADO_PARCIAL;

        return new ResultadoRetiro(
                codigo,
                aprobado.setScale(0, RoundingMode.DOWN),
                fechaValoracion(solicitud.fechaRadicacion()));
    }

    private ResultadoRetiro rechazo(CodigoResultado codigo) {
        return new ResultadoRetiro(codigo, CERO, null);
    }

    private LocalDate fechaValoracion(LocalDate fechaRadicacion) {
        if (fechaRadicacion.getDayOfMonth() <= 25) {
            return fechaRadicacion;
        }

        LocalDate candidata = fechaRadicacion.plusDays(1);
        while (!esDiaHabil(candidata)) {
            candidata = candidata.plusDays(1);
        }
        return candidata;
    }

    private boolean esDiaHabil(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY
                && dia != DayOfWeek.SUNDAY
                && !FESTIVOS_RPG.contains(fecha);
    }
}
