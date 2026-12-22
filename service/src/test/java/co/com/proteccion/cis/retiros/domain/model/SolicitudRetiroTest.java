package co.com.proteccion.cis.retiros.domain.model;

import static co.com.proteccion.cis.retiros.Solicitudes.vivienda;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import co.com.proteccion.cis.retiros.Solicitudes;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("Invariantes de la solicitud")
class SolicitudRetiroTest {

    static Stream<Arguments> invalidas() {
        return Stream.of(
                Arguments.of("fechaRadicacion", vivienda().radicadaEl(null)),
                Arguments.of("fechaRadicacion", vivienda().radicadaEl("+10000-01-01")),
                Arguments.of("fechaAfiliacion", vivienda().afiliadoEl(null)),
                Arguments.of("fechaAfiliacion", vivienda().afiliadoEl("0000-01-01")),
                Arguments.of("motivo", vivienda().motivo(null)),
                Arguments.of("motivo", vivienda().motivo("")),
                Arguments.of("motivo", vivienda().motivo("VIV")),
                Arguments.of("saldoDisponible", vivienda().saldo(null)),
                Arguments.of("saldoDisponible", vivienda().saldo("-0.01")),
                Arguments.of("saldoDisponible", vivienda().saldo("1.001")),
                Arguments.of("saldoDisponible", vivienda().saldo("10000000000000")),
                Arguments.of("valorEmbargos", vivienda().embargos(null)),
                Arguments.of("valorEmbargos", vivienda().embargos("-1")),
                Arguments.of("valorMatricula", vivienda().matricula(null)),
                Arguments.of("valorMatricula", vivienda().matricula("-1")),
                Arguments.of("valorMatricula", vivienda().matricula("1.5")),
                Arguments.of("montoSolicitado", vivienda().monto(null)),
                Arguments.of("montoSolicitado", vivienda().monto("0.5")),
                Arguments.of("montoSolicitado", vivienda().monto("1E+13")),
                Arguments.of("montoSolicitado", vivienda().monto("1E+2147483647")),
                Arguments.of("montoSolicitado", vivienda().monto("1E-2147483647")),
                Arguments.of("montoSolicitado", vivienda().monto("-10000000000000")));
    }

    @ParameterizedTest(name = "{0} #{index}")
    @MethodSource("invalidas")
    @DisplayName("Rechaza datos fuera de los límites del archivo RETCESPF e indica el campo")
    void rechaza(String campo, Solicitudes solicitud) {
        assertThatExceptionOfType(SolicitudInvalidaException.class)
                .isThrownBy(solicitud::crear)
                .satisfies(error -> assertThat(error.campo()).isEqualTo(campo));
    }

    @Test
    @DisplayName("Normaliza la escala de los montos")
    void normaliza() {
        var solicitud = vivienda().saldo("1E+3").monto("5E+2").crear();

        assertThat(solicitud.saldoDisponible().toString()).isEqualTo("1000.00");
        assertThat(solicitud.montoSolicitado().toString()).isEqualTo("500");
    }
}
