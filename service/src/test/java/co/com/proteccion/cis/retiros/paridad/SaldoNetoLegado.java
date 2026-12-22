package co.com.proteccion.cis.retiros.paridad;

import java.math.BigDecimal;

import co.com.proteccion.cis.retiros.domain.port.PoliticaSaldoNeto;

/**
 * Comportamiento del legado: valor absoluto, así que aprueba sobre dinero embargado. Vive solo en pruebas para
 * que no se pueda activar en el servicio.
 */
final class SaldoNetoLegado implements PoliticaSaldoNeto {

    @Override
    public BigDecimal calcular(BigDecimal saldoDisponible, BigDecimal valorEmbargos) {
        return saldoDisponible.subtract(valorEmbargos).abs();
    }
}
