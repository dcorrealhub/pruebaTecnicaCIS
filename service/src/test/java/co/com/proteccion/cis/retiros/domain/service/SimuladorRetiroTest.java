package co.com.proteccion.cis.retiros.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.FechaValoracionFueraDeRangoException;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SaldoNetoFueraDeRangoException;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SimuladorRetiroTest {

    private static final String RADICACION = "2026-03-10";
    private static final String CON_ANTIGUEDAD = "2019-05-20";
    private static final String TRES_MESES = "2025-12-10";
    private static final String ULTIMA_FECHA = "9999-12-31";

    private final SimuladorRetiro simulador =
            new SimuladorRetiro(new CalculadoraFechaValoracion(fecha -> false));

    @ParameterizedTest(name = "monto {0}")
    @DisplayName("RN-02, RN-03: monto menor o igual que 0 es R04, con monto 0 y sin fecha")
    @CsvSource({"0", "-1", "-50000"})
    void montoInvalido(String monto) {
        verificarRechazo(simular(RADICACION, "VI", CON_ANTIGUEDAD, "1000000", "0", "0", monto), CodigoResultado.R04);
    }

    @ParameterizedTest(name = "motivo \"{0}\"")
    @DisplayName("RN-02, RN-04: un motivo distinto de VI o ED es R01")
    @CsvSource({"XX", "CA", "vi", "ed", "''"})
    void motivoInvalido(String motivo) {
        verificarRechazo(simular(RADICACION, motivo, CON_ANTIGUEDAD, "1000000", "0", "0", "500000"), CodigoResultado.R01);
    }

    @ParameterizedTest(name = "motivo {0}")
    @DisplayName("RN-02, RN-06: embargos iguales al saldo es R03")
    @CsvSource({"VI", "ED"})
    void sinSaldo(String motivo) {
        verificarRechazo(simular(RADICACION, motivo, CON_ANTIGUEDAD, "1000000.00", "1000000.00", "700000", "500000"),
                CodigoResultado.R03);
    }

    @ParameterizedTest(name = "afiliación {0}")
    @DisplayName("RN-02, RN-08: VI con menos de 12 meses es R02, también con afiliación posterior")
    @CsvSource({"2025-04-01", "2026-04-01"})
    void sinAntiguedad(String afiliacion) {
        verificarRechazo(simular(RADICACION, "VI", afiliacion, "1000000", "0", "0", "500000"), CodigoResultado.R02);
    }

    @Test
    @DisplayName("RN-08: VI con 12 meses exactos de calendario cumple")
    void doceMeses() {
        verificar(simular(RADICACION, "VI", "2025-03-31", "1000000", "0", "0", "500000"), CodigoResultado.A00, "500000");
    }

    @ParameterizedTest(name = "motivo {0}, solicitado {1}, embargos {2}, afiliación {3}: {4}")
    @DisplayName("RN-03, RN-04, RN-06, RN-08: la precedencia es R04, R01, R03, R02")
    @CsvSource({
            "XX, 0, 1000000, " + TRES_MESES + ", R04",
            "XX, 500000, 1000000, " + TRES_MESES + ", R01",
            "VI, 500000, 1000000, " + TRES_MESES + ", R03",
            "VI, 500000, 0, " + TRES_MESES + ", R02"
    })
    void precedencia(String motivo, String solicitado, String embargos, String afiliacion, CodigoResultado codigo) {
        verificarRechazo(simular(RADICACION, motivo, afiliacion, "1000000", embargos, "0", solicitado), codigo);
    }

    @ParameterizedTest(name = "saldo {0}, embargos {1}, solicitado {2}: {3} por {4}")
    @DisplayName("RN-05: aprueba sobre el valor absoluto del neto (riesgo conocido, P1)")
    @CsvSource({
            "129823063.35, 214520042.24, 2612000, A00, 2612000",
            "-1000000.00, 0.00, 1000000, A01, 900000",
            "1000000.00, -1000000.00, 2000000, A01, 1800000"
    })
    void netoAbsoluto(String saldo, String embargos, String solicitado, CodigoResultado codigo, String aprobado) {
        verificar(simular(RADICACION, "VI", CON_ANTIGUEDAD, saldo, embargos, "0", solicitado), codigo, aprobado);
    }

    @ParameterizedTest(name = "solicitado {0}: {1} por {2}")
    @DisplayName("RN-07, RN-09, RN-11, RN-12: VI aprueba el menor entre lo solicitado y el máximo")
    @CsvSource({
            "899999, A00, 899999",
            "900000, A00, 900000",
            "900001, A01, 900000"
    })
    void topeVivienda(String solicitado, CodigoResultado codigo, String aprobado) {
        verificar(simular(RADICACION, "VI", CON_ANTIGUEDAD, "1000000.00", "0", "0", solicitado), codigo, aprobado);
    }

    @Test
    @DisplayName("RN-09: la matrícula no afecta a VI")
    void matriculaEnVivienda() {
        verificar(simular(RADICACION, "VI", CON_ANTIGUEDAD, "1000000", "0", "1", "900000"), CodigoResultado.A00, "900000");
    }

    @Test
    @DisplayName("RN-07, RN-12: un neto de 1.11 se aprueba por 0 (A01)")
    void maximoCero() {
        verificar(simular(RADICACION, "VI", CON_ANTIGUEDAD, "1.11", "0", "0", "1000"), CodigoResultado.A01, "0");
    }

    @ParameterizedTest(name = "{4}: matrícula {0}, solicitado {1}: {2} por {3}")
    @DisplayName("RN-10, RN-11, RN-12: ED aprueba el menor entre lo solicitado, el máximo y la matrícula")
    @CsvSource({
            "400000, 500000, A01, 400000, limita la matrícula",
            "950000, 1000000, A01, 900000, limita el máximo",
            "400000, 300000, A00, 300000, limita lo solicitado",
            "400000, 400000, A00, 400000, solicitado igual al tope",
            "0, 500000, A01, 0, matrícula 0",
            "-7000, 500000, A01, -7000, matrícula negativa"
    })
    void topeEducacion(String matricula, String solicitado, CodigoResultado codigo, String aprobado, String situacion) {
        verificar(simular(RADICACION, "ED", CON_ANTIGUEDAD, "1000000", "0", matricula, solicitado), codigo, aprobado);
    }

    @ParameterizedTest(name = "afiliación {0}")
    @DisplayName("RN-10: ED no exige antigüedad")
    @CsvSource({TRES_MESES, "2026-04-01"})
    void educacionSinAntiguedad(String afiliacion) {
        verificar(simular(RADICACION, "ED", afiliacion, "1000000", "0", "700000", "500000"), CodigoResultado.A00, "500000");
    }

    @ParameterizedTest(name = "motivo {0}, solicitado {1}: {2}")
    @DisplayName("C-3: R04 y R01 tienen prioridad sobre el neto que no cabe")
    @CsvSource({
            "VI, 0, R04",
            "XX, 500000, R01"
    })
    void rechazosAntesDelNetoQueNoCabe(String motivo, String solicitado, CodigoResultado codigo) {
        verificarRechazo(simular(RADICACION, motivo, CON_ANTIGUEDAD, "9999999999999.99", "-0.01", "0", solicitado), codigo);
    }

    @Test
    @DisplayName("C-3: el neto que no cabe tiene prioridad sobre R02 (VI con menos de 12 meses)")
    void netoQueNoCabeAntesDeLaAntiguedad() {
        assertThatThrownBy(() -> simular(RADICACION, "VI", TRES_MESES, "9999999999999.99", "-0.01", "0", "500000"))
                .isInstanceOf(SaldoNetoFueraDeRangoException.class);
    }

    @ParameterizedTest(name = "motivo {0}, solicitado {1}, embargos {2}, afiliación {3}: {4}")
    @DisplayName("C-8: los cuatro rechazos tienen prioridad sobre la fecha que no cabe")
    @CsvSource({
            "VI, 0, 0, " + CON_ANTIGUEDAD + ", R04",
            "XX, 500000, 0, " + CON_ANTIGUEDAD + ", R01",
            "VI, 500000, 1000000, " + CON_ANTIGUEDAD + ", R03",
            "VI, 500000, 0, 9999-10-01, R02"
    })
    void rechazosAntesDeLaFechaQueNoCabe(
            String motivo, String solicitado, String embargos, String afiliacion, CodigoResultado codigo) {
        verificarRechazo(simular(ULTIMA_FECHA, motivo, afiliacion, "1000000", embargos, "0", solicitado), codigo);
    }

    @Test
    @DisplayName("C-8: una solicitud que se aprobaría el 9999-12-31 no tiene fecha de valoración")
    void fechaQueNoCabe() {
        assertThatThrownBy(() -> simular(ULTIMA_FECHA, "VI", CON_ANTIGUEDAD, "1000000", "0", "0", "500000"))
                .isInstanceOf(FechaValoracionFueraDeRangoException.class);
    }

    @Test
    @DisplayName("RN-14: una aprobación después del día 25 lleva la fecha del siguiente día hábil")
    void fechaDespuesDelCorte() {
        var resultado = simular("2025-11-29", "VI", CON_ANTIGUEDAD, "1000000", "0", "0", "500000");

        assertThat(resultado.fechaValoracion()).isEqualTo("2025-12-01");
    }

    private ResultadoSimulacion simular(String radicacion, String motivo, String afiliacion,
            String saldo, String embargos, String matricula, String solicitado) {
        return simulador.simular(new SolicitudRetiro(LocalDate.parse(radicacion), motivo, LocalDate.parse(afiliacion),
                new BigDecimal(saldo), new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(solicitado)));
    }

    private static void verificar(ResultadoSimulacion resultado, CodigoResultado codigo, String aprobado) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(aprobado);
        assertThat(resultado.fechaValoracion()).isEqualTo(RADICACION);
    }

    private static void verificarRechazo(ResultadoSimulacion resultado, CodigoResultado codigo) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isZero();
        assertThat(resultado.fechaValoracion()).isNull();
    }
}
