package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Simula un retiro parcial con las reglas de RETCES01.
 *
 * <p>El orden de las validaciones es parte del contrato: define qué código gana cuando aplican varios.
 */
public final class SimuladorRetiro {

    private final CalculadoraFechaValoracion fechaValoracion;

    public SimuladorRetiro(CalendarioFestivos calendario) {
        this.fechaValoracion = new CalculadoraFechaValoracion(Objects.requireNonNull(calendario, "calendario"));
    }

    /**
     * Evalúa la solicitud y devuelve el código, el monto aprobado y la fecha de valoración.
     */
    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R04);
        }
        Optional<MotivoRetiro> motivo = MotivoRetiro.desdeCodigo(solicitud.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R01);
        }
        BigDecimal neto = LiquidacionSaldo.neto(solicitud.saldoDisponible(), solicitud.valorEmbargos());
        if (neto.signum() == 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R03);
        }
        if (!motivo.get().cumpleAntiguedad(solicitud)) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R02);
        }
        return aprobar(solicitud, motivo.get().tope(LiquidacionSaldo.maximo(neto), solicitud));
    }

    private ResultadoSimulacion aprobar(SolicitudRetiro solicitud, BigDecimal tope) {
        BigDecimal solicitado = solicitud.montoSolicitado();
        boolean apruebaTodo = solicitado.compareTo(tope) <= 0;
        return ResultadoSimulacion.aprobado(
                apruebaTodo ? CodigoResultado.A00 : CodigoResultado.A01,
                apruebaTodo ? solicitado : tope,
                fechaValoracion.calcular(solicitud.fechaRadicacion()));
    }
}
