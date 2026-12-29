package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaEmbargos;
import java.math.BigDecimal;
import java.util.Optional;

/** RN-03: después de descontar los embargos debe quedar saldo. */
final class ReglaSaldoNeto implements ReglaValidacion {

    private final PoliticaEmbargos politica;

    ReglaSaldoNeto(PoliticaEmbargos politica) {
        this.politica = politica;
    }

    BigDecimal neto(SolicitudRetiro solicitud) {
        return politica.neto(solicitud.saldoDisponible(), solicitud.valorEmbargos());
    }

    @Override
    public CodigoResultado codigoRechazo() {
        return CodigoResultado.R03;
    }

    @Override
    public Optional<ReglaAplicada> evaluar(SolicitudRetiro solicitud) {
        BigDecimal neto = neto(solicitud);
        boolean cumple = neto.signum() > 0;
        return Optional.of(ReglaAplicada.validacion("RN-03", cumple, politica, detalle(solicitud, neto)));
    }

    private static String detalle(SolicitudRetiro solicitud, BigDecimal neto) {
        String diferencia = neto.abs().toPlainString();
        if (neto.signum() < 0) {
            return "Los embargos superan el saldo disponible en " + diferencia + ".";
        }
        if (neto.signum() == 0) {
            return "No queda saldo después de descontar los embargos.";
        }
        if (solicitud.valorEmbargos().compareTo(solicitud.saldoDisponible()) > 0) {
            return "Los embargos superan el saldo, pero el legado usa la diferencia en valor absoluto: "
                    + diferencia + ".";
        }
        return "El saldo después de embargos es " + diferencia + ".";
    }
}
