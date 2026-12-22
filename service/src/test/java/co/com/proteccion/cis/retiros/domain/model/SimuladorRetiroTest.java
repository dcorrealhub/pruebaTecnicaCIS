package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.SolicitudesDePrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;

import static co.com.proteccion.cis.retiros.SolicitudesDePrueba.educacion;
import static co.com.proteccion.cis.retiros.SolicitudesDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;

class SimuladorRetiroTest {

    private static final Set<LocalDate> FESTIVOS =
            Set.of(LocalDate.parse("2024-03-28"), LocalDate.parse("2024-03-29"));

    private final SimuladorRetiro simulador = new SimuladorRetiro(FESTIVOS::contains);

    private ResultadoSimulacion simular(SolicitudesDePrueba solicitud) {
        return simulador.simular(solicitud.crear());
    }

    private static void assertRechazo(ResultadoSimulacion resultado, CodigoResultado codigo) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isZero();
        assertThat(resultado.fechaValoracion()).isEmpty();
    }

    private static void assertAprobado(ResultadoSimulacion resultado, CodigoResultado codigo, String monto) {
        assertThat(resultado.codigo()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(monto);
        assertThat(resultado.fechaValoracion()).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-50000"})
    @DisplayName("RN-01: monto cero o negativo se rechaza con R04")
    void rechazaMontoNoPositivo(String monto) {
        assertRechazo(simular(vivienda().conMonto(monto)), CodigoResultado.R04);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CA", "XX", "vi", "V"})
    @DisplayName("RN-02: motivo distinto de VI o ED se rechaza con R01")
    void rechazaMotivoDesconocido(String motivo) {
        assertRechazo(simular(vivienda().conMotivo(motivo)), CodigoResultado.R01);
    }

    @Test
    @DisplayName("CB-03: el monto inválido se evalúa antes que el motivo")
    void montoInvalidoGanaAlMotivo() {
        assertRechazo(simular(vivienda().conMotivo("XX").conMonto("0")), CodigoResultado.R04);
    }

    @Test
    @DisplayName("RN-04: saldo igual a embargos se rechaza con R03")
    void rechazaSinSaldo() {
        assertRechazo(simular(vivienda().conEmbargos("1000000.00")), CodigoResultado.R03);
    }

    @Test
    @DisplayName("CB-02: la falta de saldo se evalúa antes que la antigüedad")
    void sinSaldoGanaALaAntiguedad() {
        var solicitud = vivienda().conEmbargos("1000000.00").conAfiliacion("2026-03-01");

        assertRechazo(simular(solicitud), CodigoResultado.R03);
    }

    @Test
    @DisplayName("DT-01: con embargo mayor que el saldo aprueba sobre el valor absoluto, como el legado")
    void embargoMayorQueSaldoConservaElLegado() {
        var solicitud = vivienda().conSaldo("1000000.00").conEmbargos("3000000.00").conMonto("5000000");

        assertAprobado(simular(solicitud), CodigoResultado.A01, "1800000");
    }

    @Test
    @DisplayName("RN-05: el máximo se trunca a pesos")
    void truncaElMaximo() {
        var solicitud = vivienda().conSaldo("8805359.41").conEmbargos("3094261.94").conMonto("6852586");

        assertAprobado(simular(solicitud), CodigoResultado.A01, "5139987");
    }

    @ParameterizedTest
    @CsvSource({"2025-10-18, 2026-10-17", "2025-01-31, 2026-01-01"})
    @DisplayName("DT-02: 12 meses calendario bastan aunque falten días para el año")
    void antiguedadIgnoraElDia(String afiliacion, String radicacion) {
        var solicitud = vivienda().conAfiliacion(afiliacion).conRadicacion(radicacion);

        assertAprobado(simular(solicitud), CodigoResultado.A00, "100000");
    }

    @ParameterizedTest
    @CsvSource({"2025-02-01, 2026-01-31", "2026-05-01, 2026-01-31"})
    @DisplayName("RN-06: menos de 12 meses calendario se rechaza con R02")
    void rechazaAntiguedadInsuficiente(String afiliacion, String radicacion) {
        var solicitud = vivienda().conAfiliacion(afiliacion).conRadicacion(radicacion);

        assertRechazo(simular(solicitud), CodigoResultado.R02);
    }

    @Test
    @DisplayName("RN-08: educación no exige antigüedad")
    void educacionNoExigeAntiguedad() {
        assertAprobado(simular(educacion().conAfiliacion("2026-03-01")), CodigoResultado.A00, "100000");
    }

    @ParameterizedTest
    @CsvSource({"500000, 500000", "950000, 900000", "0, 0"})
    @DisplayName("RN-08: el tope de educación es el menor entre el máximo y la matrícula")
    void topeDeEducacion(String matricula, String aprobado) {
        var solicitud = educacion().conMatricula(matricula).conMonto("999999");

        assertAprobado(simular(solicitud), CodigoResultado.A01, aprobado);
    }

    @Test
    @DisplayName("CB-05: un máximo que se trunca a cero aprueba cero, como el legado")
    void maximoTruncadoACero() {
        assertAprobado(simular(vivienda().conSaldo("1.00")), CodigoResultado.A01, "0");
    }

    @ParameterizedTest
    @CsvSource({"900000, A00, 900000", "900001, A01, 900000"})
    @DisplayName("RN-10: pedir justo el tope aprueba el total; un peso más, el parcial")
    void limiteDelTope(String monto, CodigoResultado codigo, String aprobado) {
        assertAprobado(simular(vivienda().conMonto(monto)), codigo, aprobado);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-09-25, 2026-09-25, día 25",
            "2025-02-08, 2025-02-08, sábado antes del corte",
            "2025-08-28, 2025-08-29, siguiente día hábil",
            "2025-11-29, 2025-12-01, salta el domingo",
            "2024-03-27, 2024-04-01, salta festivos y fin de semana",
            "2026-04-30, 2026-05-01, festivo ausente de la tabla (DT-03)"})
    @DisplayName("RN-11 y RN-12: fecha de valoración")
    void fechaDeValoracion(String radicacion, LocalDate esperada, String situacion) {
        var resultado = simular(vivienda().conRadicacion(radicacion));

        assertThat(resultado.fechaValoracion()).as(situacion).contains(esperada);
    }
}
