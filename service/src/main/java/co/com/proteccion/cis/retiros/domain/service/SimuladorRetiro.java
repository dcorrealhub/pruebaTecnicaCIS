package co.com.proteccion.cis.retiros.domain.service;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.MotivoRetiro;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Evalúa una solicitud de retiro parcial. Equivale al proceso principal de RETCES01.
 *
 * <p>El orden de las validaciones es parte del contrato: define qué código recibe una solicitud que
 * incumple varias reglas. Ver {@code spec/spec.md}, sección 2.
 */
public final class SimuladorRetiro {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");

    private final CalculadorFechaValoracion fechaValoracion;

    public SimuladorRetiro(CalculadorFechaValoracion fechaValoracion) {
        this.fechaValoracion = fechaValoracion;
    }

    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R04);
        }
        Optional<MotivoRetiro> motivo = MotivoRetiro.desdeCodigo(solicitud.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R01);
        }
        // D1: el legado aplicaba valor absoluto y aprobaba retiros con embargos mayores que el saldo.
        if (solicitud.saldoNeto().signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R03);
        }
        if (!motivo.get().cumpleAntiguedad(solicitud)) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R02);
        }
        BigDecimal aprobado = solicitud.montoSolicitado().min(motivo.get().tope(solicitud, maximo(solicitud)));
        return ResultadoSimulacion.aprobado(solicitud.montoSolicitado(), aprobado,
                fechaValoracion.calcular(solicitud.fechaRadicacion()));
    }

    /** Máximo a retirar, truncado a pesos como la asignación a packed(13:0) del legado (RN-04, D3). */
    private static BigDecimal maximo(SolicitudRetiro solicitud) {
        return solicitud.saldoNeto().multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);
    }
}
