package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRegla;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Simula un retiro parcial: reemplaza a RETCES01.
 *
 * <p>Las validaciones van en el orden del legado (RN-01, RN-02, RN-03, RN-05) y la primera que falla termina el
 * proceso con un rechazo (RN-10). Si todas pasan, calcula el monto (RN-04, RN-06, RN-07) y la fecha de
 * valoración (RN-08, RN-09, RN-11).
 */
public final class SimuladorRetiro {

    private final ReglaSaldoNeto saldoNeto;
    private final List<ReglaValidacion> validaciones;
    private final ReglaMaximoRetiro maximoRetiro;
    private final ReglaTopeMatricula topeMatricula = new ReglaTopeMatricula();
    private final ReglaAprobacion aprobacion = new ReglaAprobacion();
    private final ReglaFechaValoracion fechaValoracion;

    public SimuladorRetiro(PoliticasRetiro politicas, CalendarioFestivos calendario) {
        this.saldoNeto = new ReglaSaldoNeto(politicas.embargos());
        this.validaciones = List.of(new ReglaMontoSolicitado(), new ReglaMotivo(), saldoNeto,
                new ReglaAntiguedad(politicas.antiguedad()));
        this.maximoRetiro = new ReglaMaximoRetiro(politicas.redondeo());
        this.fechaValoracion = new ReglaFechaValoracion(new ReglaDiaHabil(politicas.festivos(), calendario));
    }

    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        List<ReglaAplicada> reglas = new ArrayList<>();
        for (ReglaValidacion validacion : validaciones) {
            Optional<ReglaAplicada> evaluada = validacion.evaluar(solicitud);
            evaluada.ifPresent(reglas::add);
            if (evaluada.filter(r -> r.resultado() == ResultadoRegla.NO_CUMPLE).isPresent()) {
                return ResultadoSimulacion.rechazado(validacion.codigoRechazo(), reglas);
            }
        }
        return aprobar(solicitud, reglas);
    }

    private ResultadoSimulacion aprobar(SolicitudRetiro solicitud, List<ReglaAplicada> reglas) {
        BigDecimal maximo = maximoRetiro.calcular(saldoNeto.neto(solicitud));
        reglas.add(maximoRetiro.explicar(maximo));

        BigDecimal tope = topeMatricula.tope(solicitud, maximo);
        topeMatricula.explicar(solicitud, maximo).ifPresent(reglas::add);

        BigDecimal aprobado = aprobacion.aprobado(solicitud.montoSolicitado(), tope);
        CodigoResultado codigo = aprobacion.codigo(solicitud.montoSolicitado(), aprobado);
        reglas.add(aprobacion.explicar(codigo, aprobado));

        LocalDate valoracion = fechaValoracion.valorar(solicitud.fechaRadicacion());
        reglas.addAll(fechaValoracion.explicar(solicitud.fechaRadicacion(), valoracion));

        return new ResultadoSimulacion(codigo, aprobado, valoracion, reglas);
    }
}
