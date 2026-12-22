package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Casos de borde de la spec §6, incluidos los que el golden no cubre. Datos ficticios. */
class SimuladorRetiroParcialTest {

    private static final String RADICACION = "2025-06-10";
    private static final String AFILIACION_ANTIGUA = "2020-01-15";

    private final SimuladorRetiroParcial simulador = new SimuladorRetiroParcial(
            new SaldoNetoSinEmbargo(), new CalculadoraFechaValoracion(fecha -> false));

    @ParameterizedTest(name = "{0}")
    @CsvSource(textBlock = """
            monto y motivo invalidos gana R04,  XX, 2020-01-15, 1000, 0,    0,   0,    R04, 0
            monto negativo,                     VI, 2020-01-15, 1000, 0,    0,   -1,   R04, 0
            motivo en minuscula,                vi, 2020-01-15, 1000, 0,    0,   100,  R01, 0
            calamidad en evaluacion,            CA, 2020-01-15, 1000, 0,    0,   100,  R01, 0
            motivo invalido antes que saldo,    CA, 2020-01-15, 0,    0,    0,   100,  R01, 0
            embargo igual al saldo,             VI, 2020-01-15, 1000, 1000, 0,   100,  R03, 0
            embargo mayor al saldo,             VI, 2020-01-15, 1000, 2000, 0,   100,  R03, 0
            saldo antes que antiguedad,         VI, 2025-06-01, 1000, 1000, 0,   100,  R03, 0
            once meses en vivienda,             VI, 2024-07-01, 1000, 0,    0,   100,  R02, 0
            doce meses ignorando el dia,        VI, 2024-06-30, 1000, 0,    0,   100,  A00, 100
            afiliacion posterior en vivienda,   VI, 2026-01-01, 1000, 0,    0,   100,  R02, 0
            afiliacion posterior en educacion,  ED, 2026-01-01, 1000, 0,    500, 100,  A00, 100
            educacion no exige antiguedad,      ED, 2025-06-01, 1000, 0,    500, 100,  A00, 100
            educacion topa en la matricula,     ED, 2020-01-15, 1000, 0,    500, 800,  A01, 500
            educacion con matricula cero,       ED, 2020-01-15, 1000, 0,    0,   800,  A01, 0
            neto infimo trunca a cero,          VI, 2020-01-15, 1.11, 0,    0,   800,  A01, 0
            trunca sin redondear,               VI, 2020-01-15, 1001, 0,    0,   5000, A01, 900
            pide exactamente el maximo,         VI, 2020-01-15, 1000, 0,    0,   900,  A00, 900
            """)
    void aplicaLasReglasEnOrden(String escenario, String motivo, String afiliacion, String saldo, String embargos,
            String matricula, String solicitado, CodigoResultado codigo, String aprobado) {
        SolicitudRetiro solicitud = solicitud(motivo, afiliacion, saldo, embargos, matricula, solicitado);

        ResultadoSimulacion resultado = simulador.simular(solicitud);

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(aprobado);
    }

    @Test
    void unRechazoNoTieneFechaDeValoracion() {
        SolicitudRetiro solicitud = solicitud("VI", AFILIACION_ANTIGUA, "1000", "0", "0", "0");

        ResultadoSimulacion resultado = simulador.simular(solicitud);

        assertThat(resultado.fechaValoracion()).isEmpty();
    }

    @Test
    void elTextoDeSolicitudYResultadoNoExponeMontos() {
        SolicitudRetiro solicitud = solicitud("VI", AFILIACION_ANTIGUA, "987654", "0", "0", "123456");

        String texto = solicitud.toString() + simulador.simular(solicitud);

        assertThat(texto).doesNotContain("987654").doesNotContain("123456");
    }

    @ParameterizedTest(name = "afiliacion {0}")
    @CsvSource({"+999999999-01-01", "+178956973-01-01"})
    void unaAfiliacionExtremaNoDesbordaLaAntiguedad(String afiliacion) {
        SolicitudRetiro solicitud = solicitud("VI", afiliacion, "1000", "0", "0", "100");

        ResultadoSimulacion resultado = simulador.simular(solicitud);

        assertThat(resultado.codigo()).isEqualTo(CodigoResultado.R02);
    }

    @ParameterizedTest(name = "{0} negativo")
    @CsvSource({
            "saldoDisponible, -1,   0,     0",
            "valorEmbargos,   1000, -0.01, 0",
            "valorMatricula,  1000, 0,     -1"
    })
    void unValorNegativoLanzaUnaExcepcionDeDominio(String campo, String saldo, String embargos, String matricula) {
        assertThatThrownBy(() -> solicitud("ED", AFILIACION_ANTIGUA, saldo, embargos, matricula, "100"))
                .isInstanceOf(EntradaInvalidaException.class)
                .hasMessageContaining(campo);
    }

    private static SolicitudRetiro solicitud(String motivo, String afiliacion, String saldo, String embargos,
            String matricula, String solicitado) {
        return new SolicitudRetiro(LocalDate.parse(RADICACION), motivo, LocalDate.parse(afiliacion),
                new BigDecimal(saldo), new BigDecimal(embargos), new BigDecimal(matricula),
                new BigDecimal(solicitado));
    }
}
