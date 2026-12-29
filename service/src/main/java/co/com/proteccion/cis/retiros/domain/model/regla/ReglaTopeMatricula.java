package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.util.Optional;

/** RN-06: en educación el tope es el menor entre el máximo y la matrícula. En vivienda es el máximo. */
final class ReglaTopeMatricula {

    BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo) {
        return solicitud.es(Motivo.ED) ? maximo.min(solicitud.valorMatricula()) : maximo;
    }

    Optional<ReglaAplicada> explicar(SolicitudRetiro solicitud, BigDecimal maximo) {
        if (!solicitud.es(Motivo.ED)) {
            return Optional.empty();
        }
        boolean mandaMatricula = solicitud.valorMatricula().compareTo(maximo) < 0;
        return Optional.of(ReglaAplicada.calculo("RN-06", null,
                (mandaMatricula ? "El tope es el valor de la matrícula: " : "El tope es el máximo a retirar: ")
                        + tope(solicitud, maximo).toPlainString() + "."));
    }
}
