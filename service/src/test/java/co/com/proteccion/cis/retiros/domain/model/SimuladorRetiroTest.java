package co.com.proteccion.cis.retiros.domain.model;

import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.A00;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.A01;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R01;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R02;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R03;
import static co.com.proteccion.cis.retiros.domain.model.CodigoResultado.R04;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.Fuentes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Casos borde que los dorados no prueban (sección 6 de la spec). */
class SimuladorRetiroTest {

    private final Calendario calendario = Fuentes.calendario();
    private final SimuladorRetiro simulador = new SimuladorRetiro();

    @ParameterizedTest(name = "monto {5}, motivo {0}, embargo {3} -> {6}")
    @DisplayName("RN-01, B17: con varios rechazos a la vez gana R04, R01, R03, R02")
    @CsvSource({
            "XX, 2026-01-01, 1000.00, 1000.00, 0, 0,   R04",
            "XX, 2026-01-01, 1000.00, 1000.00, 0, 100, R01",
            "VI, 2026-01-01, 1000.00, 1000.00, 0, 100, R03",
            "VI, 2026-01-01, 1000.00, 0.00,    0, 100, R02"})
    void ordenDeValidacion(String motivo, String afiliacion, String saldo, String embargos, String matricula,
                           String solicitado, CodigoResultado esperado) {
        assertRechazo(simular(Solicitudes.de("2026-03-10", motivo, afiliacion, saldo, embargos, matricula, solicitado)),
                esperado);
    }

    @ParameterizedTest(name = "monto {0}")
    @DisplayName("RN-02: monto cero o negativo")
    @ValueSource(strings = {"0", "-1", "-9999999999999"})
    void montoInvalido(String solicitado) {
        assertRechazo(simular(Solicitudes.vivienda("1000", "0", solicitado)), R04);
    }

    @ParameterizedTest(name = "motivo [{0}]")
    @DisplayName("RN-03: solo VI y ED, en mayúsculas y sin normalizar; CA no está activo")
    @ValueSource(strings = {"CA", "XX", "vi", "Ed", "V", "", "  "})
    void motivoInvalido(String motivo) {
        assertRechazo(simular(Solicitudes.de("2026-03-10", motivo, "2020-01-01", "1000", "0", "500", "100")), R01);
    }

    @Test
    @DisplayName("RN-04, B1 y B2: embargo igual o mayor que el saldo")
    void sinSaldoNeto() {
        assertRechazo(simular(Solicitudes.vivienda("1000.00", "1000.00", "100")), R03);
        assertRechazo(simular(Solicitudes.vivienda("1000.00", "1000.01", "100")), R03);
    }

    @Test
    @DisplayName("RN-05, B3: con neto de $1,11 el máximo es 0 y se aprueba A01 por 0; con $1,12 ya es 1")
    void netoMinimo() {
        assertAprobado(simular(Solicitudes.vivienda("1.11", "0", "100")), A01, "0");
        assertAprobado(simular(Solicitudes.vivienda("1.12", "0", "100")), A01, "1");
    }

    @Test
    @DisplayName("RN-09, B4: justo antes, en y después del tope")
    void solicitadoFrenteAlTope() {
        assertAprobado(simular(Solicitudes.vivienda("1000", "0", "899")), A00, "899");
        assertAprobado(simular(Solicitudes.vivienda("1000", "0", "900")), A00, "900");
        assertAprobado(simular(Solicitudes.vivienda("1000", "0", "901")), A01, "900");
    }

    @Test
    @DisplayName("RN-06, B6 y B16: vivienda con 11 meses calendario o afiliación futura")
    void viviendaSinAntiguedad() {
        assertRechazo(simular(Solicitudes.de("2026-03-31", "VI", "2025-04-01", "1000", "0", "0", "100")), R02);
        assertRechazo(simular(Solicitudes.de("2026-03-10", "VI", "2027-06-01", "1000", "0", "0", "100")), R02);
    }

    @Test
    @DisplayName("RN-06, B7 y B16: educación no exige antigüedad ni valida la afiliación futura")
    void educacionSinAntiguedad() {
        assertAprobado(simular(Solicitudes.educacion("2026-01-01", "1000", "500", "100")), A00, "100");
        assertAprobado(simular(Solicitudes.educacion("2027-06-01", "1000", "500", "100")), A00, "100");
    }

    @Test
    @DisplayName("RN-08, B8 y B9: el tope de educación es el menor entre la matrícula y el 90%")
    void topeDeEducacion() {
        assertAprobado(simular(Solicitudes.educacion("2020-01-01", "1000", "0", "100")), A01, "0");
        assertAprobado(simular(Solicitudes.educacion("2020-01-01", "1000", "500", "500")), A00, "500");
        assertAprobado(simular(Solicitudes.educacion("2020-01-01", "1000", "500", "501")), A01, "500");
        assertAprobado(simular(Solicitudes.educacion("2020-01-01", "1000", "5000", "5000")), A01, "900");
    }

    @Test
    @DisplayName("RN-07: la matrícula no limita el retiro de vivienda")
    void viviendaIgnoraMatricula() {
        assertAprobado(simular(Solicitudes.de("2026-03-10", "VI", "2020-01-01", "1000", "0", "1", "900")), A00, "900");
    }

    @Test
    @DisplayName("RN-11, B15: una aprobación sin calendario falla; un rechazo no lo necesita")
    void calendarioSoloParaAprobaciones() {
        assertThatThrownBy(() -> simular(Solicitudes.de("2027-12-31", "VI", "2020-01-01", "1000", "0", "0", "100")))
                .isInstanceOf(CalendarioNoDisponible.class);
        assertRechazo(simular(Solicitudes.de("2027-12-31", "XX", "2020-01-01", "1000", "0", "0", "100")), R01);
    }

    private ResultadoSimulacion simular(SolicitudRetiro solicitud) {
        return simulador.simular(solicitud, calendario);
    }

    private static void assertAprobado(ResultadoSimulacion resultado, CodigoResultado codigo, String monto) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado().toString()).isEqualTo(monto);
        assertThat(resultado.fechaValoracion()).isEqualTo("2026-03-10");
    }

    /** RN-12: todo rechazo devuelve monto 0 y fecha nula. */
    private static void assertRechazo(ResultadoSimulacion resultado, CodigoResultado codigo) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado().toString()).isEqualTo("0");
        assertThat(resultado.fechaValoracion()).isNull();
    }
}
