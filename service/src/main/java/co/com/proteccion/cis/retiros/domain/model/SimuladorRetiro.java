package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.util.Optional;

/** Evalúa una solicitud. RN-01: el primer rechazo en orden R04, R01, R03, R02 termina la simulación. */
public final class SimuladorRetiro {

    public ResultadoSimulacion simular(SolicitudRetiro solicitud, Calendario calendario) {
        BigDecimal solicitado = solicitud.montoSolicitado();
        if (solicitado.signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R04); // RN-02
        }
        Optional<Motivo> motivo = Motivo.desdeCodigo(solicitud.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R01); // RN-03
        }
        SaldoNeto neto = SaldoNeto.de(solicitud.saldoDisponible(), solicitud.valorEmbargos());
        if (neto.agotado()) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R03); // RN-04
        }
        if (!motivo.get().cumpleAntiguedad(solicitud)) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R02); // RN-06
        }

        // RN-09: se aprueba el menor entre lo solicitado y el tope
        BigDecimal aprobado = solicitado.min(motivo.get().tope(MaximoRetiro.sobre(neto), solicitud));
        CodigoResultado codigo = aprobado.compareTo(solicitado) == 0 ? CodigoResultado.A00 : CodigoResultado.A01;
        return new ResultadoSimulacion(codigo, aprobado,
                FechaValoracion.para(solicitud.fechaRadicacion(), calendario));
    }
}
