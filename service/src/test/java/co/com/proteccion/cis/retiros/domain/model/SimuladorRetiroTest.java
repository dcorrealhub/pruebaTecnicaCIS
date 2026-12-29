package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SimuladorRetiroTest {

    private static final CalendarioFestivos CALENDARIO = new CalendarioFestivos(List.of(
            LocalDate.parse("2025-01-01"),
            LocalDate.parse("2026-05-01"),
            LocalDate.parse("2026-06-29"),
            LocalDate.parse("2027-01-01")));

    private final SimuladorRetiro simulador = new SimuladorRetiro();

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-50000"})
    @DisplayName("RN-01 y RN-11: monto no positivo se rechaza con R04")
    void montoNoPositivo(String monto) {
        assertRechazo(simular("VI", "1000", "0", "0", monto), CodigoResultado.R04);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CA", "XX", "vi", "ed", "V"})
    @DisplayName("RN-02: motivo distinto de VI o ED se rechaza con R01")
    void motivoNoValido(String motivo) {
        assertRechazo(simular(motivo, "1000", "0", "0", "100"), CodigoResultado.R01);
    }

    @ParameterizedTest
    @CsvSource({"VI,1000.00,1000.00", "ED,1000.00,1000.00", "VI,1000.00,1000.01", "ED,1000.00,5000.00", "VI,0,0"})
    @DisplayName("RN-03: sin saldo neto positivo se rechaza con R03")
    void sinSaldoNeto(String motivo, String saldo, String embargos) {
        assertRechazo(simular(motivo, saldo, embargos, "500", "100"), CodigoResultado.R03);
    }

    @Test
    @DisplayName("Orden: el monto se valida antes que el motivo")
    void montoAntesQueMotivo() {
        assertRechazo(simular("XX", "0", "0", "0", "0"), CodigoResultado.R04);
    }

    @Test
    @DisplayName("Orden: el motivo se valida antes que el saldo")
    void motivoAntesQueSaldo() {
        assertRechazo(simular("XX", "0", "0", "0", "100"), CodigoResultado.R01);
    }

    @Test
    @DisplayName("Orden: el saldo se valida antes que la antigüedad")
    void saldoAntesQueAntiguedad() {
        assertRechazo(simular("2025-09-24", "2025-09-01", "VI", "100", "100", "0", "100"), CodigoResultado.R03);
    }

    @ParameterizedTest
    @CsvSource({
        "5.00,5",   // 4,50 sube
        "4.99,4",   // 4,491 baja
        "15.00,14", // 13,50 sube
        "0.55,0"    // 0,495 baja a cero: caso borde P5
    })
    @DisplayName("RN-04 y RN-06: el máximo es el 90 % del neto con HALF_UP")
    void redondeoDelMaximo(String saldo, String maximo) {
        assertResultado(simular("VI", saldo, "0", "0", "1000"), CodigoResultado.A01, maximo);
    }

    @ParameterizedTest
    @CsvSource({
        "2024-12-10,2025-12-09,R02",
        "2024-12-10,2025-12-10,A00",
        "2024-02-29,2025-02-27,R02",
        "2024-02-29,2025-02-28,A00"
    })
    @DisplayName("RN-05: vivienda exige un año por aniversario exacto")
    void antiguedadPorAniversario(String afiliacion, String radicacion, CodigoResultado esperado) {
        ResultadoSimulacion resultado = simular(radicacion, afiliacion, "VI", "10000000", "0", "0", "1000000");

        assertThat(resultado.codigo()).isEqualTo(esperado);
    }

    @Test
    @DisplayName("RN-07: educación no exige antigüedad")
    void educacionSinAntiguedad() {
        assertResultado(simular("2025-09-24", "2025-09-23", "ED", "1000", "0", "500", "400"),
                CodigoResultado.A00, "400");
    }

    @Test
    @DisplayName("Caso borde P4: una afiliación posterior a la radicación solo se rechaza en vivienda")
    void afiliacionPosteriorALaRadicacion() {
        assertResultado(simular("2025-09-24", "2030-01-01", "ED", "1000", "0", "500", "400"),
                CodigoResultado.A00, "400");
        assertRechazo(simular("2025-09-24", "2030-01-01", "VI", "1000", "0", "0", "400"), CodigoResultado.R02);
    }

    @ParameterizedTest
    @CsvSource({
        "500,A01,500",  // limita la matrícula
        "2000,A01,900", // limita el máximo
        "0,A01,0"       // caso borde P1
    })
    @DisplayName("RN-07: el tope de educación es el menor entre máximo y matrícula")
    void topeDeEducacion(String matricula, CodigoResultado codigo, String aprobado) {
        assertResultado(simular("ED", "1000", "0", matricula, "1000"), codigo, aprobado);
    }

    @Test
    @DisplayName("RN-06: vivienda ignora la matrícula")
    void viviendaIgnoraMatricula() {
        assertResultado(simular("VI", "1000", "0", "1", "800"), CodigoResultado.A00, "800");
    }

    @ParameterizedTest
    @CsvSource({"899,A00,899", "900,A00,900", "901,A01,900"})
    @DisplayName("RN-08: aprobación total hasta el tope y parcial por encima")
    void aprobacionTotalOParcial(String solicitado, CodigoResultado codigo, String aprobado) {
        assertResultado(simular("VI", "1000", "0", "0", solicitado), codigo, aprobado);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-07-25,2026-07-25", // sábado, día de corte
        "2026-05-01,2026-05-01", // festivo antes del corte
        "2026-07-26,2026-07-27", // primer día después del corte
        "2026-06-26,2026-06-30", // fin de semana y festivo
        "2026-04-30,2026-05-04", // festivo y fin de semana
        "2026-12-31,2027-01-04"  // cruce de año
    })
    @DisplayName("RN-09 y RN-10: fecha de valoración según el día de corte")
    void fechaDeValoracion(String radicacion, LocalDate valoracion) {
        ResultadoSimulacion resultado = simular(radicacion, "2010-01-01", "VI", "1000", "0", "0", "100");

        assertThat(resultado.fechaValoracion()).isEqualTo(valoracion);
    }

    @Test
    @DisplayName("RN-10: un año sin festivos cargados falla de forma explícita")
    void anioSinFestivos() {
        assertThatThrownBy(() -> simular("2027-12-31", "2010-01-01", "VI", "1000", "0", "0", "100"))
                .isInstanceOf(CalendarioNoDisponibleException.class)
                .hasMessageContaining("2028");
    }

    @Test
    @DisplayName("Un rechazo no necesita calendario")
    void rechazoSinCalendario() {
        assertRechazo(simular("2027-12-31", "2010-01-01", "XX", "1000", "0", "0", "100"), CodigoResultado.R01);
    }

    private ResultadoSimulacion simular(String motivo, String saldo, String embargos, String matricula, String monto) {
        return simular("2025-09-24", "2010-01-01", motivo, saldo, embargos, matricula, monto);
    }

    private ResultadoSimulacion simular(String radicacion, String afiliacion, String motivo, String saldo,
            String embargos, String matricula, String monto) {
        return simulador.simular(new SolicitudRetiro(LocalDate.parse(radicacion), motivo, LocalDate.parse(afiliacion),
                new BigDecimal(saldo), new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(monto)),
                CALENDARIO);
    }

    private static void assertRechazo(ResultadoSimulacion resultado, CodigoResultado codigo) {
        assertResultado(resultado, codigo, "0");
        assertThat(resultado.fechaValoracion()).isNull();
    }

    private static void assertResultado(ResultadoSimulacion resultado, CodigoResultado codigo, String monto) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(monto);
    }
}
