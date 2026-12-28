package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SimuladorRetiroTest {

    private final SimuladorRetiro simulador = new SimuladorRetiro(new CalendarioFestivosCsv());

    @ParameterizedTest(name = "{0} {1} afiliado {2} saldo {3} embargos {4} matrícula {5} pide {6} -> {7} {8}")
    @CsvSource({
        // saldo neto cero
        "2026-03-10, VI, 2020-01-01, 100,     100,    0,    50,   R03, 0",
        // ED con matrícula 0
        "2026-03-10, ED, 2020-01-01, 1000,    0,      0,    50,   A01, 0",
        // 1111.99 * 0.90 = 1000.791 -> 1000
        "2026-03-10, VI, 2020-01-01, 1111.99, 0,      0,    5000, A01, 1000",
        // 1001.67 * 0.90 = 901.503 -> 901, igual a lo pedido
        "2026-03-10, VI, 2020-01-01, 1001.67, 0,      0,    901,  A00, 901",
        // precedencias R04 > R01 > R03 > R02
        "2026-03-10, XX, 2020-01-01, 100,     0,      0,    0,    R04, 0",
        "2026-03-10, XX, 2020-01-01, 100,     0,      0,    -1,   R04, 0",
        "2026-03-10, XX, 2020-01-01, 100,     100,    0,    50,   R01, 0",
        "2026-03-10, VI, 2026-03-01, 100,     100,    0,    50,   R03, 0",
        // antigüedad 11 y 12 meses, ignorando el día
        "2026-03-10, VI, 2025-04-01, 1000,    0,      0,    50,   R02, 0",
        "2026-03-01, VI, 2025-03-31, 1000,    0,      0,    50,   A00, 50",
        // motivos
        "2026-03-10, vi, 2020-01-01, 1000,    0,      0,    50,   R01, 0",
        "2026-03-10, CA, 2020-01-01, 1000,    0,      0,    50,   R01, 0",
        // embargos mayores que el saldo
        "2026-03-10, VI, 2020-01-01, 1000,    3000,   0,    1800, A00, 1800",
    })
    void reglas(LocalDate radicacion, String motivo, LocalDate afiliacion, BigDecimal saldo, BigDecimal embargos,
            BigDecimal matricula, BigDecimal solicitado, CodigoResultado codigo, BigDecimal aprobado) {
        var resultado = simulador.simular(
                new SolicitudRetiro(radicacion, motivo, afiliacion, saldo, embargos, matricula, solicitado));

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(aprobado);
        assertThat(resultado.fechaValoracion()).isEqualTo(codigo.name().startsWith("A") ? radicacion : null);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-03-25, 2026-03-25",
        "2026-03-26, 2026-03-27",
        "2025-11-29, 2025-12-01",
        // 2027-03-26 es Viernes Santo en el CSV
        "2027-03-26, 2027-03-29",
    })
    void fechaDeValoracion(LocalDate radicacion, LocalDate esperada) {
        assertThat(simulador.simular(solicitud(radicacion, 50)).fechaValoracion()).isEqualTo(esperada);
    }

    @Test
    void sinCoberturaDeCalendarioFalla() {
        // El candidato 2028-01-01 es sábado: igual debe fallar.
        assertThatThrownBy(() -> simulador.simular(solicitud(LocalDate.parse("2027-12-31"), 50)))
                .isInstanceOf(CalendarioNoDisponibleException.class);
    }

    @Test
    void rechazoODiaHastaElCorteNoConsultaElCalendario() {
        var sinConsultas = new SimuladorRetiro(fecha -> {
            throw new AssertionError("no debe consultar el calendario: " + fecha);
        });

        assertThat(sinConsultas.simular(solicitud(LocalDate.parse("2030-01-28"), 0)).codigo())
                .isEqualTo(CodigoResultado.R04);
        assertThat(sinConsultas.simular(solicitud(LocalDate.parse("2030-01-25"), 50)).codigo())
                .isEqualTo(CodigoResultado.A00);
    }

    @Test
    void toStringNoExponeSaldosNiMontos() {
        var solicitud = new SolicitudRetiro(LocalDate.parse("2026-03-10"), "VI", LocalDate.parse("2020-01-01"),
                new BigDecimal("111"), new BigDecimal("222"), new BigDecimal("333"), new BigDecimal("444"));

        assertThat(solicitud.toString()).doesNotContain("111", "222", "333", "444");
    }

    private static SolicitudRetiro solicitud(LocalDate radicacion, int solicitado) {
        return new SolicitudRetiro(radicacion, "VI", LocalDate.parse("2020-01-01"),
                new BigDecimal("1000"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(solicitado));
    }
}
