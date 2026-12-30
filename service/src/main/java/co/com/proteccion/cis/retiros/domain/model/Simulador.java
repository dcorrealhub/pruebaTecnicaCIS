package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.*;

public final class Simulador {
    private static final BigDecimal PORCENTAJE = new BigDecimal("0.90");

    public Resultado evaluar(Solicitud solicitud) {
        BigDecimal pedido = solicitud.montoSolicitado();
        if (pedido.signum() <= 0) {
            return Resultado.rechazo(R04);
        }
        boolean vivienda = "VI".equals(solicitud.motivo());
        if (!vivienda && !"ED".equals(solicitud.motivo())) {
            return Resultado.rechazo(R01);
        }
        BigDecimal neto = solicitud.saldoDisponible().subtract(solicitud.valorEmbargos()).abs();
        if (neto.signum() == 0) {
            return Resultado.rechazo(R03);
        }
        if (neto.setScale(2, RoundingMode.UNNECESSARY).precision() > 15) {
            throw new ArithmeticException("Neto fuera de packed(15:2)");
        }
        BigDecimal maximo = neto.multiply(PORCENTAJE).setScale(0, RoundingMode.DOWN);
        if (vivienda && ChronoUnit.MONTHS.between(YearMonth.from(solicitud.fechaAfiliacion()),
                YearMonth.from(solicitud.fechaRadicacion())) < 12) {
            return Resultado.rechazo(R02);
        }
        BigDecimal tope = vivienda ? maximo : maximo.min(solicitud.valorMatricula());
        BigDecimal aprobado = pedido.min(tope);
        CodigoResultado codigo = aprobado.compareTo(pedido) == 0 ? A00 : A01;
        return new Resultado(codigo, aprobado, CalendarioFes.valorar(solicitud.fechaRadicacion()));
    }
}
