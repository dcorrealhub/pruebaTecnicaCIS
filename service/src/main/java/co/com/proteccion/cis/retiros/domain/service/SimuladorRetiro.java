package co.com.proteccion.cis.retiros.domain.service;

import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.A00;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.A01;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R01;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R02;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R03;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R04;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SaldoNeto;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** Aplica las reglas en el orden del RPG. La primera que rechaza termina el proceso. */
public class SimuladorRetiro {

    private static final int MESES_MINIMOS_VIVIENDA = 12;

    private final CalculadoraFechaValoracion calculadoraFecha;

    public SimuladorRetiro(CalculadoraFechaValoracion calculadoraFecha) {
        this.calculadoraFecha = calculadoraFecha;
    }

    public ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        // RN-03
        if (solicitud.montoSolicitado().signum() <= 0) {
            return ResultadoSimulacion.rechazado(R04);
        }
        // RN-04
        Optional<Motivo> motivo = Motivo.desde(solicitud.motivo());
        if (motivo.isEmpty()) {
            return ResultadoSimulacion.rechazado(R01);
        }
        // RN-05 y C-3: un neto que no cabe interrumpe aquí, antes de RN-06 y RN-08.
        SaldoNeto neto = SaldoNeto.calcular(solicitud.saldoDisponible(), solicitud.valorEmbargos());
        // RN-06
        if (neto.esCero()) {
            return ResultadoSimulacion.rechazado(R03);
        }
        // RN-08
        if (motivo.get() == Motivo.VI && solicitud.mesesDeAntiguedad() < MESES_MINIMOS_VIVIENDA) {
            return ResultadoSimulacion.rechazado(R02);
        }

        BigDecimal tope = tope(motivo.get(), neto.maximoARetirar(), solicitud.valorMatricula());
        // RN-11
        BigDecimal aprobado = solicitud.montoSolicitado().min(tope);
        // RN-12
        CodigoResultado codigo = aprobado.compareTo(solicitud.montoSolicitado()) == 0 ? A00 : A01;
        // RN-13, RN-14 y C-8: solo se llega aquí si ninguna regla rechazó.
        LocalDate fechaValoracion = calculadoraFecha.calcular(solicitud.fechaRadicacion());
        return new ResultadoSimulacion(codigo, aprobado, fechaValoracion);
    }

    private static BigDecimal tope(Motivo motivo, BigDecimal maximo, BigDecimal matricula) {
        return switch (motivo) {
            case VI -> maximo; // RN-09
            case ED -> maximo.min(matricula); // RN-10
        };
    }
}
