package co.com.proteccion.cis.retiros.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;

import static co.com.proteccion.cis.retiros.domain.model.SolicitudDePrueba.educacion;
import static co.com.proteccion.cis.retiros.domain.model.SolicitudDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;

class SimuladorRetiroTest {

    private static final Set<LocalDate> FESTIVOS = Set.of(
            LocalDate.parse("2024-03-25"), LocalDate.parse("2024-03-28"), LocalDate.parse("2024-03-29"));

    private final SimuladorRetiro simulador = new SimuladorRetiro(FESTIVOS::contains);

    @ParameterizedTest(name = "monto {0} -> {1}")
    @CsvSource({"-1, R04", "0, R04", "1, A00"})
    @DisplayName("RN-02: un monto menor o igual a 0 es inválido")
    void validaMonto(String monto, CodigoResultado esperado) {
        assertThat(simular(vivienda().monto(monto)).codigo()).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "motivo ''{0}''")
    @ValueSource(strings = {"CA", "XX", "vi", "V", ""})
    @DisplayName("RN-03, CB-15: solo se aceptan VI y ED exactos")
    void rechazaMotivoNoValido(String motivo) {
        assertThat(simular(vivienda().motivo(motivo)).codigo()).isEqualTo(CodigoResultado.R01);
    }

    @Test
    @DisplayName("AC-09, CB-10: el monto se valida antes que el motivo")
    void montoAntesQueMotivo() {
        assertThat(simular(vivienda().motivo("XX").monto("0")).codigo()).isEqualTo(CodigoResultado.R04);
    }

    @Test
    @DisplayName("CB-11: el saldo se valida antes que la antigüedad")
    void saldoAntesQueAntiguedad() {
        var solicitud = vivienda().embargos("1000000.00").afiliado("2025-03-01");

        assertThat(simular(solicitud).codigo()).isEqualTo(CodigoResultado.R03);
    }

    @Test
    @DisplayName("RN-03, RN-05: el motivo se valida antes que el saldo")
    void motivoAntesQueSaldo() {
        assertThat(simular(vivienda().motivo("CA").embargos("1000000.00")).codigo()).isEqualTo(CodigoResultado.R01);
    }

    @Test
    @DisplayName("AC-05, RN-05, RN-16: sin saldo neto rechaza, con monto 0 y sin fecha")
    void rechazaSinSaldo() {
        ResultadoSimulacion resultado = simular(vivienda().embargos("1000000.00"));

        assertThat(resultado.codigo()).isEqualTo(CodigoResultado.R03);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo("0");
        assertThat(resultado.fechaValoracion()).isNull();
    }

    @ParameterizedTest(name = "embargo {0} -> {1} {2}")
    @CsvSource({"999998.88, A01, 1", "1000000.00, R03, 0", "1000000.01, R03, 0", "3000000.00, R03, 0"})
    @DisplayName("AC-06, RN-04, RN-05, CB-07, CB-08, CB-17: un embargo igual o mayor que el saldo se rechaza, a diferencia del legado")
    void embargoIgualOMayorQueElSaldo(String embargos, CodigoResultado codigo, String aprobado) {
        ResultadoSimulacion resultado = simular(vivienda().embargos(embargos));

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(aprobado);
    }

    @ParameterizedTest(name = "saldo {0} -> máximo {1}")
    @CsvSource({"1.11, 0", "1.12, 1", "2.22, 1", "5711097.47, 5139987"})
    @DisplayName("AC-02, RN-06, CB-18: el máximo se trunca a pesos, no se redondea")
    void truncaElMaximo(String saldo, String maximo) {
        ResultadoSimulacion resultado = simular(vivienda().saldo(saldo).monto("9999999"));

        assertThat(resultado.codigo()).isEqualTo(CodigoResultado.A01);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(maximo);
    }

    @ParameterizedTest(name = "afiliado {0}, radicado {1} -> {2}")
    @CsvSource({
            "2025-01-01, 2025-12-31, R02",
            "2025-01-31, 2026-01-01, A00",
            "2025-01-01, 2026-02-01, A00",
            "2026-05-01, 2026-01-10, R02"})
    @DisplayName("AC-07, RN-07, RN-08, CB-05, CB-06, CB-14: la antigüedad cuenta meses calendario e ignora el día")
    void antiguedadPorMesCalendario(String afiliacion, String radicacion, CodigoResultado esperado) {
        assertThat(simular(vivienda().afiliado(afiliacion).radicada(radicacion)).codigo()).isEqualTo(esperado);
    }

    @Test
    @DisplayName("RN-10, CB-13: educación no exige antigüedad")
    void educacionSinAntiguedad() {
        assertThat(simular(educacion("500000").afiliado("2025-03-01")).codigo()).isEqualTo(CodigoResultado.A00);
    }

    @ParameterizedTest(name = "matrícula {0} -> {1} {2}")
    @CsvSource({"0, A01, 0", "99999, A01, 99999", "100000, A00, 100000", "100001, A00, 100000"})
    @DisplayName("AC-03, RN-10, CB-12: educación se limita a la matrícula")
    void educacionLimitadaPorMatricula(String matricula, CodigoResultado codigo, String aprobado) {
        ResultadoSimulacion resultado = simular(educacion(matricula));

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(aprobado);
    }

    @Test
    @DisplayName("RN-10: educación también se limita al 90 % del saldo neto")
    void educacionLimitadaPorSaldo() {
        ResultadoSimulacion resultado = simular(educacion("5000000").monto("5000000"));

        assertThat(resultado.montoAprobado()).isEqualByComparingTo("900000");
    }

    @Test
    @DisplayName("RN-09: en vivienda la matrícula no limita")
    void viviendaIgnoraMatricula() {
        assertThat(simular(educacion("1").motivo("VI")).codigo()).isEqualTo(CodigoResultado.A00);
    }

    @ParameterizedTest(name = "solicitado {0} -> {1} {2}")
    @CsvSource({"899999, A00, 899999", "900000, A00, 900000", "900001, A01, 900000"})
    @DisplayName("RN-11, RN-12, CB-09: aprobado total hasta el tope y parcial por encima")
    void comparaContraElTope(String monto, CodigoResultado codigo, String aprobado) {
        ResultadoSimulacion resultado = simular(vivienda().monto(monto));

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(aprobado);
    }

    @ParameterizedTest(name = "radicado {0} -> valorado {1}")
    @CsvSource({
            "2025-02-08, 2025-02-08",
            "2025-01-25, 2025-01-25",
            "2024-03-25, 2024-03-25",
            "2025-03-26, 2025-03-27",
            "2025-02-28, 2025-03-03",
            "2025-11-29, 2025-12-01",
            "2024-03-27, 2024-04-01",
            "2024-02-28, 2024-02-29"})
    @DisplayName("RN-13, RN-14, CB-01 a CB-04, CB-16: después del día 25 se valora el siguiente día hábil")
    void calculaFechaDeValoracion(String radicacion, LocalDate esperada) {
        assertThat(simular(vivienda().radicada(radicacion)).fechaValoracion()).isEqualTo(esperada);
    }

    private ResultadoSimulacion simular(SolicitudDePrueba solicitud) {
        return simulador.simular(solicitud.crear());
    }
}
