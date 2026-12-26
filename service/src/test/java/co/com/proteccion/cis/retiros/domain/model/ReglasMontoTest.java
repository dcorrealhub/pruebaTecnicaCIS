package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** RN-04 y RN-05 por separado, para poder cambiar una sin tocar la otra. */
class ReglasMontoTest {

    @ParameterizedTest(name = "saldo {0} - embargos {1} = {2}, agotado: {3}")
    @DisplayName("RN-04: no hay saldo neto si los embargos igualan o superan el saldo")
    @CsvSource({
            "1000.00, 999.99,  0.01, false",
            "1000.00, 1000.00, 0.00, true",
            "1000.00, 1000.01, -0.01, true",
            "0.00,    0.00,    0.00, true"})
    void saldoNeto(BigDecimal saldo, BigDecimal embargos, BigDecimal neto, boolean agotado) {
        SaldoNeto calculado = SaldoNeto.de(saldo, embargos);

        assertThat(calculado.valor()).isEqualByComparingTo(neto);
        assertThat(calculado.agotado()).isEqualTo(agotado);
    }

    @ParameterizedTest(name = "90% de {0} = {1}")
    @DisplayName("RN-05: el 90% se trunca al peso, también cuando los centavos pasan de la mitad")
    @CsvSource({
            "1000.00,          900",
            "1.11,             0",
            "1.12,             1",
            "1001.10,          900",
            "1001.11,          900",
            "1001.12,          901",
            "5711097.47,       5139987",
            "9999999999999.99, 8999999999999"})
    void maximoTruncado(BigDecimal neto, String maximo) {
        assertThat(MaximoRetiro.sobre(new SaldoNeto(neto)).toString()).isEqualTo(maximo);
    }
}
