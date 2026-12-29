package co.com.proteccion.cis.retiros.domain.model;

import static co.com.proteccion.cis.retiros.SolicitudDePrueba.educacion;
import static co.com.proteccion.cis.retiros.SolicitudDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import co.com.proteccion.cis.retiros.SolicitudDePrueba;

class SolicitudRetiroTest {

    static Stream<Arguments> datosInvalidos() {
        return Stream.of(
                Arguments.of("fechaRadicacion", vivienda().radicada(null)),
                Arguments.of("fechaRadicacion", vivienda().radicada("+10000-01-01")),
                Arguments.of("fechaRadicacion", vivienda().radicada("9999-12-31")),
                Arguments.of("motivo", vivienda().motivo(null)),
                Arguments.of("motivo", vivienda().motivo("MUYLARGOVI-")),
                Arguments.of("motivo", vivienda().motivo("V\u0000")),
                Arguments.of("fechaAfiliacion", vivienda().afiliada(null)),
                Arguments.of("fechaAfiliacion", vivienda().afiliada("0000-12-31")),
                Arguments.of("saldoDisponible", vivienda().saldo(null)),
                Arguments.of("saldoDisponible", vivienda().saldo("1.001")),
                Arguments.of("saldoDisponible", vivienda().saldo("10000000000000")),
                Arguments.of("valorEmbargos", vivienda().embargos(null)),
                Arguments.of("valorEmbargos", vivienda().embargos("0.001")),
                Arguments.of("valorMatricula", educacion(null)),
                Arguments.of("valorMatricula", educacion("0.5")),
                Arguments.of("montoSolicitado", vivienda().monto(null)),
                Arguments.of("montoSolicitado", vivienda().monto("1.5")),
                Arguments.of("montoSolicitado", vivienda().monto("10000000000000")),
                Arguments.of("saldoDisponible", vivienda().saldo("1E+2147483647")),
                Arguments.of("valorEmbargos", vivienda().embargos("1E+2147483647")),
                Arguments.of("valorMatricula", educacion("1E+2147483647")),
                Arguments.of("montoSolicitado", vivienda().monto("1E+2147483647")),
                Arguments.of("saldoDisponible - valorEmbargos",
                        vivienda().saldo("9999999999999.99").embargos("-0.01")));
    }

    @ParameterizedTest(name = "{0} ({index})")
    @MethodSource("datosInvalidos")
    @DisplayName("Rechaza los datos que no caben en los campos del legado")
    void datoInvalido(String campo, SolicitudDePrueba solicitud) {
        assertThatExceptionOfType(DatoInvalidoException.class)
                .isThrownBy(solicitud::crear)
                .satisfies(e -> assertThat(e.campo()).isEqualTo(campo));
    }

    @Test
    @DisplayName("Acepta los valores máximos y los ceros a la derecha")
    void valoresLimite() {
        assertThatCode(() -> vivienda().saldo("9999999999999.99").monto("9999999999999").crear())
                .doesNotThrowAnyException();
        assertThatCode(() -> vivienda().saldo("100.1000").monto("5E+5").crear()).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Fija la escala de los importes, sin importar cómo se escribieron")
    void escalaDeLosImportes() {
        SolicitudRetiro solicitud = vivienda().saldo("1E+6").embargos("0.1").monto("500000.0").crear();

        assertThat(solicitud.saldoDisponible()).hasToString("1000000.00");
        assertThat(solicitud.valorEmbargos()).hasToString("0.10");
        assertThat(solicitud.montoSolicitado()).hasToString("500000");
    }

    @Test
    @DisplayName("El texto de la solicitud y del resultado no expone importes")
    void textoSinImportes() {
        SolicitudRetiro solicitud = vivienda().saldo("7654321").embargos("11223").monto("98765").crear();
        ResultadoSimulacion resultado = new ResultadoSimulacion(
                CodigoResultado.A00, solicitud.montoSolicitado(), solicitud.fechaRadicacion());

        assertThat(solicitud.toString() + resultado).doesNotContain("7654321", "11223", "98765");
    }

    @Test
    @DisplayName("La matrícula solo es obligatoria para educación")
    void matriculaOpcional() {
        assertThat(vivienda().matricula(null).crear().valorMatricula()).isZero();
    }
}
