package co.com.proteccion.cis.retiros.domain.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

/** RN-04 y RN-05: saldo neto de embargos y máximo permitido (subrutina srNeto). */
public final class CalculadoraSaldo {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");

    public BigDecimal neto(SolicitudRetiro solicitud) {
        // MEJORA M1: el legado usa valor absoluto y aprueba con embargos mayores que el saldo; negocio pide
        // rechazar con R03. No corregir sin aprobación.
        return solicitud.saldoDisponible().subtract(solicitud.valorEmbargos()).abs();
    }

    public BigDecimal maximo(BigDecimal neto) {
        // MEJORA M3: el legado trunca a pesos enteros; negocio pide redondear. No corregir sin aprobación.
        return neto.multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);
    }
}
