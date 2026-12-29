package co.com.proteccion.cis.retiros.domain.service;

import static co.com.proteccion.cis.retiros.SolicitudDePrueba.educacion;
import static co.com.proteccion.cis.retiros.SolicitudDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import co.com.proteccion.cis.retiros.SolicitudDePrueba;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;

class SimuladorRetiroTest {

    private final SimuladorRetiro simulador = SimuladorRetiro.conReglasDelLegado(fecha -> false);

    @ParameterizedTest(name = "monto {0}")
    @CsvSource({"0", "-1", "-50000"})
    @DisplayName("RN-02: un monto menor o igual a cero se rechaza con R04")
    void montoInvalido(String monto) {
        comprobarRechazo(vivienda().monto(monto), CodigoResultado.R04);
    }

    @ParameterizedTest(name = "motivo ''{0}''")
    @CsvSource({"CA", "XX", "vi", "''", "'VI '"})
    @DisplayName("RN-03 y RN-11: un motivo distinto de VI y ED se rechaza con R01")
    void motivoNoValido(String motivo) {
        comprobarRechazo(vivienda().motivo(motivo), CodigoResultado.R01);
    }

    @Test
    @DisplayName("RN-04: sin saldo neto se rechaza con R03")
    void sinSaldo() {
        comprobarRechazo(vivienda().embargos("1000000.00"), CodigoResultado.R03);
        comprobarRechazo(educacion("800000").embargos("1000000"), CodigoResultado.R03);
    }

    @Test
    @DisplayName("RN-02 a RN-06: si fallan varias reglas, gana la primera del legado")
    void ordenDeLosRechazos() {
        comprobarRechazo(vivienda().monto("0").motivo("CA").embargos("1000000"), CodigoResultado.R04);
        comprobarRechazo(vivienda().motivo("CA").embargos("1000000"), CodigoResultado.R01);
        comprobarRechazo(vivienda().embargos("1000000").afiliada("2026-01-01"), CodigoResultado.R03);
    }

    @ParameterizedTest(name = "solicita {0}: {1} por {2}")
    @CsvSource({
        "899999, A00, 899999",
        "900000, A00, 900000",
        "900001, A01, 900000"
    })
    @DisplayName("RN-08: aprueba el total hasta el tope y parcial por encima")
    void limiteDelTope(String monto, CodigoResultado codigo, String aprobado) {
        comprobarAprobacion(vivienda().monto(monto), codigo, aprobado);
    }

    @ParameterizedTest(name = "matrícula {0}: {1} por {2}")
    @CsvSource({
        "300000,  A01, 300000",
        "499999,  A01, 499999",
        "500000,  A00, 500000",
        "2000000, A00, 500000"
    })
    @DisplayName("RN-07: educación se limita al valor de la matrícula")
    void topeDeMatricula(String matricula, CodigoResultado codigo, String aprobado) {
        comprobarAprobacion(educacion(matricula), codigo, aprobado);
    }

    @Test
    @DisplayName("RN-07: el 90 % también limita educación si la matrícula es mayor")
    void maximoEnEducacion() {
        comprobarAprobacion(educacion("2000000").monto("950000"), CodigoResultado.A01, "900000");
    }

    @Test
    @DisplayName("RN-07: educación no exige antigüedad")
    void educacionSinAntiguedad() {
        comprobarAprobacion(educacion("800000").afiliada("2026-03-09"), CodigoResultado.A00, "500000");
    }

    @Test
    @DisplayName("RN-06: vivienda ignora el valor de la matrícula")
    void viviendaIgnoraMatricula() {
        comprobarAprobacion(vivienda().matricula("1"), CodigoResultado.A00, "500000");
    }

    @Test
    @DisplayName("RN-10: la aprobación incluye la fecha calculada desde la radicación")
    void fechaDeValoracion() {
        ResultadoSimulacion resultado = simulador.simular(vivienda().radicada("2025-11-28").crear());

        assertThat(resultado.fechaValoracion()).isEqualTo(LocalDate.of(2025, 12, 1));
    }

    @Test
    @Tag("mejora-M1")
    @DisplayName("RN-04, MEJORA M1: con embargos mayores que el saldo, el legado aprueba sobre la diferencia")
    void embargosMayoresQueElSaldo() {
        comprobarAprobacion(vivienda().embargos("1500000"), CodigoResultado.A01, "450000");
    }

    @Test
    @Tag("mejora-M4")
    @DisplayName("RN-06, MEJORA M4: bastan 12 cambios de mes, aunque no se cumpla el aniversario")
    void antiguedadPorMesesCalendario() {
        comprobarAprobacion(vivienda().afiliada("2025-03-31"), CodigoResultado.A00, "500000");
        comprobarRechazo(vivienda().afiliada("2025-04-01"), CodigoResultado.R02);
    }

    @Test
    @Tag("mejora-M5")
    @DisplayName("RN-04 y RN-07, MEJORA M5: el legado calcula con importes negativos")
    void importesNegativos() {
        comprobarAprobacion(vivienda().embargos("-100000").monto("990000"), CodigoResultado.A00, "990000");
        comprobarAprobacion(vivienda().saldo("-1000000"), CodigoResultado.A00, "500000");
        comprobarAprobacion(educacion("-1"), CodigoResultado.A01, "-1");
    }

    @Test
    @Tag("mejora-M6")
    @DisplayName("RN-08, MEJORA M6: el legado aprueba por 0 pesos")
    void aprobacionPorCero() {
        comprobarAprobacion(educacion("0"), CodigoResultado.A01, "0");
        comprobarAprobacion(vivienda().saldo("1.11"), CodigoResultado.A01, "0");
    }

    private void comprobarRechazo(SolicitudDePrueba solicitud, CodigoResultado codigo) {
        ResultadoSimulacion resultado = simulador.simular(solicitud.crear());

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isZero();
        assertThat(resultado.fechaValoracion()).isNull();
    }

    private void comprobarAprobacion(SolicitudDePrueba solicitud, CodigoResultado codigo, String monto) {
        ResultadoSimulacion resultado = simulador.simular(solicitud.crear());

        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(monto);
        assertThat(resultado.fechaValoracion()).isEqualTo(LocalDate.of(2026, 3, 10));
    }
}
