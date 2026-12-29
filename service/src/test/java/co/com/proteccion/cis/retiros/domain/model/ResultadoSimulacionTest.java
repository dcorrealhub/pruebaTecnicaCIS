package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ResultadoSimulacionTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 3, 10);

    @Test
    @DisplayName("No admite resultados contradictorios")
    void invariantes() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ResultadoSimulacion(CodigoResultado.A00, BigDecimal.ONE, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ResultadoSimulacion(CodigoResultado.R01, BigDecimal.ZERO, FECHA));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ResultadoSimulacion(CodigoResultado.R01, BigDecimal.ONE, null));
    }
}
