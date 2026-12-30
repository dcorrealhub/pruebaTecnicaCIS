package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.domain.model.Simulador;
import co.com.proteccion.cis.retiros.domain.model.Solicitud;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

class SimuladorTest {
    private final Simulador simulador = new Simulador();

    @ParameterizedTest
    @CsvSource({
            "CA,2025-06-01,100,0,0,R04,0",
            "VI,2025-06-01,100,0,-1,R04,0",
            "CA,2025-06-01,100,0,1,R01,0",
            "vi,2025-06-01,0,0,1,R01,0",
            "VI,2025-06-01,100,0,1,R03,0",
            "VI,2025-06-01,0,0,1,R02,0",
            "VI,2025-05-31,0,0,90,A00,90",
            "VI,2025-04-01,0,0,91,A01,90",
            "ED,2026-05-01,0,0,1,A01,0",
            "ED,2026-05-01,0,-1,1,A01,-1",
            "ED,2026-05-01,0,50,50,A00,50",
            "ED,2026-05-01,99.99,50,1,A01,0",
            "ED,2026-05-01,98.89,50,1,A01,0",
            "ED,2026-05-01,98.88,50,1,A00,1",
            "ED,2026-05-01,200.99,100,95,A01,90"
    })
    void precedenciaYTopes(String motivo, LocalDate alta, BigDecimal embargos, BigDecimal matricula,
                          BigDecimal pedido, String codigo, BigDecimal monto) {
        var fecha = LocalDate.of(2026, 5, 10);
        var salida = simulador.evaluar(new Solicitud(fecha, motivo, alta, new BigDecimal("100"),
                embargos, matricula, pedido));
        assertThat(salida.codigo().name()).isEqualTo(codigo);
        assertThat(salida.montoAprobado()).isEqualByComparingTo(monto);
        assertThat(salida.fechaValoracion()).isEqualTo(codigo.startsWith("R") ? LocalDate.of(1, 1, 1) : fecha);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-07-25,2026-07-25",
            "2026-07-26,2026-07-27",
            "2023-12-29,2024-01-02",
            "2025-12-31,2026-01-01",
            "2025-06-27,2025-06-30",
            "2026-04-30,2026-05-01"
    })
    void corteYFestivos(LocalDate radicacion, LocalDate esperada) {
        var salida = simulador.evaluar(new Solicitud(radicacion, "VI", radicacion.minusYears(1),
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE));
        assertThat(salida.fechaValoracion()).isEqualTo(esperada);
    }

    @Test
    void limitePackedYDesbordamientosTecnicos() {
        var maximo = new BigDecimal("9999999999999.99");
        var fecha = LocalDate.of(2026, 5, 10);
        var valida = new Solicitud(fecha, "VI", fecha.minusYears(1), maximo, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("9999999999999"));
        assertThat(simulador.evaluar(valida).montoAprobado()).isEqualByComparingTo("8999999999999");
        assertThatThrownBy(() -> simulador.evaluar(new Solicitud(fecha, "VI", fecha, maximo,
                maximo.negate(), BigDecimal.ZERO, BigDecimal.ONE))).isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> simulador.evaluar(new Solicitud(LocalDate.of(9999, 12, 31),
                "ED", fecha, maximo, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE)))
                .isInstanceOf(ArithmeticException.class);
    }
}
