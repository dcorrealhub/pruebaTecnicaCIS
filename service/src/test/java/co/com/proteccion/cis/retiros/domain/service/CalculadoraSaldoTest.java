package co.com.proteccion.cis.retiros.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraSaldoTest {

    @Tag("mejora-M3")
    @ParameterizedTest(name = "neto {0}: máximo {1}")
    @CsvSource({
        "1000000.00, 900000",
        "1.11,       0",
        "1.12,       1",
        "2.21,       1",
        "2.22,       1",
        "2.23,       2"
    })
    @DisplayName("RN-05, MEJORA M3: el máximo se trunca a pesos enteros, no se redondea")
    void maximoTruncado(BigDecimal neto, BigDecimal maximo) {
        assertThat(new CalculadoraSaldo().maximo(neto)).isEqualTo(maximo);
    }
}
