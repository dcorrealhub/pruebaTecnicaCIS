package co.com.proteccion.cis.retiros.domain.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

/** Aplica las reglas en el mismo orden que RETCES01: la primera que falla termina la simulación. */
public final class SimuladorRetiro {

    private final Map<String, PoliticaMotivo> politicas;
    private final CalculadoraSaldo calculadoraSaldo;
    private final CalculadoraFechaValoracion calculadoraFecha;

    public SimuladorRetiro(
            List<PoliticaMotivo> politicas,
            CalculadoraSaldo calculadoraSaldo,
            CalculadoraFechaValoracion calculadoraFecha) {
        this.politicas = politicas.stream()
                .collect(Collectors.toUnmodifiableMap(PoliticaMotivo::motivo, Function.identity()));
        this.calculadoraSaldo = calculadoraSaldo;
        this.calculadoraFecha = calculadoraFecha;
    }

    /** Motivos activos hoy en el legado. Calamidad (CA) no está activa: RN-11. */
    public static SimuladorRetiro conReglasDelLegado(CalendarioFestivos calendario) {
        return new SimuladorRetiro(
                List.of(new PoliticaVivienda(), new PoliticaEducacion()),
                new CalculadoraSaldo(),
                new CalculadoraFechaValoracion(calendario));
    }

    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        // RN-02
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R04);
        }
        // RN-03
        PoliticaMotivo politica = politicas.get(solicitud.motivo());
        if (politica == null) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R01);
        }
        // RN-04
        BigDecimal neto = calculadoraSaldo.neto(solicitud);
        if (neto.signum() == 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R03);
        }
        // RN-06
        Optional<CodigoResultado> rechazo = politica.rechazo(solicitud);
        if (rechazo.isPresent()) {
            return ResultadoSimulacion.rechazado(rechazo.get());
        }
        // RN-05 y RN-07
        return aprobar(solicitud, politica.tope(solicitud, calculadoraSaldo.maximo(neto)));
    }

    /** RN-08. */
    private ResultadoSimulacion aprobar(SolicitudRetiro solicitud, BigDecimal tope) {
        // MEJORA M6: el legado aprueba con A01 aunque el tope sea 0; se propone un rechazo. No corregir sin aprobación.
        BigDecimal solicitado = solicitud.montoSolicitado();
        boolean total = tope.compareTo(solicitado) >= 0;
        return new ResultadoSimulacion(
                total ? CodigoResultado.A00 : CodigoResultado.A01,
                total ? solicitado : tope,
                calculadoraFecha.calcular(solicitud.fechaRadicacion()));
    }
}
