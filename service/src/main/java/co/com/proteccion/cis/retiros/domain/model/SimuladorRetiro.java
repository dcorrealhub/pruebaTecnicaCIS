package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Evalúa una solicitud. El orden de las reglas es parte del contrato (spec, sección 3). */
public final class SimuladorRetiro {

    private final Map<String, ReglaMotivo> reglasPorMotivo;

    public SimuladorRetiro(List<ReglaMotivo> reglas) {
        this.reglasPorMotivo = reglas.stream()
                .collect(Collectors.toUnmodifiableMap(ReglaMotivo::motivo, Function.identity()));
    }

    /**
     * @param esFestivo consulta al calendario; solo se usa si RN-08 necesita buscar un día hábil
     */
    public ResultadoSimulacion simular(SolicitudRetiro solicitud, Predicate<LocalDate> esFestivo) {
        // RN-01
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R04);
        }
        // RN-02
        ReglaMotivo regla = reglasPorMotivo.get(solicitud.motivo());
        if (regla == null) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R01);
        }
        // RN-03
        SaldoNeto neto = SaldoNeto.de(solicitud);
        if (neto.agotado()) {
            return ResultadoSimulacion.rechazado(CodigoResultado.R03);
        }
        // RN-05 y RN-06
        Optional<CodigoResultado> rechazo = regla.rechazo(solicitud);
        if (rechazo.isPresent()) {
            return ResultadoSimulacion.rechazado(rechazo.get());
        }
        BigDecimal tope = regla.tope(solicitud, neto.maximoRetiro());
        // RN-07
        BigDecimal montoAprobado = solicitud.montoSolicitado().min(tope);
        CodigoResultado codigo = montoAprobado.compareTo(solicitud.montoSolicitado()) == 0
                ? CodigoResultado.A00
                : CodigoResultado.A01;
        return new ResultadoSimulacion(codigo, montoAprobado,
                FechaValoracion.calcular(solicitud.fechaRadicacion(), esFestivo));
    }
}
