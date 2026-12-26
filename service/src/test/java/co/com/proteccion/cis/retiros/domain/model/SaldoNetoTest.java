package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SaldoNetoTest {

    @ParameterizedTest(name = "{3}: |{0} - {1}| = {2}")
    @DisplayName("RN-05: el neto es el valor absoluto de saldo menos embargos (riesgo conocido, P1)")
    @CsvSource({
            "1000000.00, 400000.50, 599999.50, embargos menores",
            "129823063.35, 214520042.24, 84696978.89, embargos mayores (C034)",
            "-1000000.00, 0.00, 1000000.00, saldo negativo",
            "1000000.00, -500000.00, 1500000.00, embargo negativo"
    })
    void neto(BigDecimal saldo, BigDecimal embargos, BigDecimal esperado, String situacion) {
        assertThat(SaldoNeto.calcular(saldo, embargos).valor()).isEqualByComparingTo(esperado);
    }

    @Test
    @DisplayName("RN-06: solo un neto exactamente igual a 0 es cero")
    void cero() {
        assertThat(SaldoNeto.calcular(new BigDecimal("1000000.00"), new BigDecimal("1000000")).esCero()).isTrue();
        assertThat(SaldoNeto.calcular(new BigDecimal("1000000.00"), new BigDecimal("999999.99")).esCero()).isFalse();
    }

    @ParameterizedTest(name = "{2}: 90 % de {0} = {1}")
    @DisplayName("RN-07: el máximo es el 90 % truncado a pesos enteros")
    @CsvSource({
            "109775913.08, 98798321, C001 (98798321.772)",
            "1000000.00, 900000, exacto",
            "0.01, 0, neto mínimo",
            "1.11, 0, último neto con máximo 0",
            "1.12, 1, primer neto con máximo 1"
    })
    void maximo(BigDecimal neto, BigDecimal esperado, String situacion) {
        assertThat(new SaldoNeto(neto).maximoARetirar()).isEqualTo(esperado);
    }

    @Test
    @DisplayName("RN-05, C-3: el mayor neto que cabe en wNeto se acepta")
    void limite() {
        assertThat(SaldoNeto.calcular(new BigDecimal("9999999999999.99"), BigDecimal.ZERO).valor())
                .isEqualByComparingTo("9999999999999.99");
    }

    @ParameterizedTest(name = "saldo {0}, embargos {1}")
    @DisplayName("RN-05, C-3: un neto con más de 13 dígitos enteros no se calcula")
    @CsvSource({
            "9999999999999.99, -0.01",
            "-9999999999999.99, 0.01"
    })
    void fueraDeRango(BigDecimal saldo, BigDecimal embargos) {
        assertThatThrownBy(() -> SaldoNeto.calcular(saldo, embargos))
                .isInstanceOf(SaldoNetoFueraDeRangoException.class);
    }
}
