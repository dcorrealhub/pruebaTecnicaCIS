package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import java.math.BigDecimal;

/** RN-07: se aprueba el menor valor entre lo solicitado y el tope. */
final class ReglaAprobacion {

    BigDecimal aprobado(BigDecimal solicitado, BigDecimal tope) {
        return solicitado.min(tope);
    }

    CodigoResultado codigo(BigDecimal solicitado, BigDecimal aprobado) {
        return aprobado.compareTo(solicitado) == 0 ? CodigoResultado.A00 : CodigoResultado.A01;
    }

    ReglaAplicada explicar(CodigoResultado codigo, BigDecimal aprobado) {
        return ReglaAplicada.calculo("RN-07", null, codigo == CodigoResultado.A00
                ? "Se aprueba todo lo solicitado: " + aprobado.toPlainString() + "."
                : "Lo solicitado supera el tope; se aprueba " + aprobado.toPlainString() + ".");
    }
}
