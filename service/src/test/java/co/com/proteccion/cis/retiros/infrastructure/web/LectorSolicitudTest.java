package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LectorSolicitudTest {

    private static final Duration LIMITE = Duration.ofSeconds(2);

    // La misma lectura de decimales que application.yml.
    private final ObjectMapper json = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build();

    @ParameterizedTest(name = "saldo {0} se lee como {1}")
    @DisplayName("10.2, C-11: los importes que caben se leen exactos")
    @CsvSource({
            "9999999999999.99, 9999999999999.99",
            "-9999999999999.99, -9999999999999.99",
            "0.1, 0.10",
            "10.500, 10.50",
            "1E3, 1000.00",
            "0, 0"
    })
    void importesExactos(String enviado, BigDecimal leido) throws Exception {
        assertThat(leer(peticion("VI", enviado, "1", "1000")).saldoDisponible()).isEqualTo(leido);
    }

    @ParameterizedTest(name = "monto {0} se lee como {1}")
    @DisplayName("C-11: un entero escrito con decimal cero o exponente queda como entero")
    @CsvSource({"1000.0, 1000", "1E3, 1000", "9999999999999, 9999999999999", "-50000, -50000"})
    void enteros(String enviado, BigDecimal leido) throws Exception {
        assertThat(leer(peticion("VI", "1", "1", enviado)).montoSolicitado()).isEqualTo(leido);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Un exponente enorme se rechaza sin expandir el número, en menos de 2 segundos")
    // 1E+99999999 es el caso lento: con más exponente, Java falla enseguida por desbordamiento.
    @ValueSource(strings = {"1E+99999999", "1E+999999999", "-1E+999999999", "1E-999999999", "1.5E+2147483000", "100E2147483647"})
    void exponenteEnorme(String numero) {
        List<String> campos = assertTimeoutPreemptively(LIMITE,
                () -> camposConError(peticion("ED", numero, numero, numero)));

        assertThat(campos).containsExactly("saldoDisponible", "valorMatricula", "montoSolicitado");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Un cero con exponente enorme vale 0 y tampoco se expande")
    @ValueSource(strings = {"0E+999999999", "0E-999999999", "0.0E+2147483000"})
    void ceroConExponenteEnorme(String numero) {
        SolicitudRetiro solicitud = assertTimeoutPreemptively(LIMITE,
                () -> leer(peticion("ED", numero, numero, numero)));

        assertThat(solicitud.saldoDisponible()).isEqualTo(BigDecimal.ZERO);
        assertThat(solicitud.montoSolicitado()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("C-1: sin matrícula, vale 0 en VI y falta en ED")
    void matriculaAusente() throws Exception {
        assertThat(leer(peticion("VI", "1", "null", "1")).valorMatricula()).isZero();
        assertThat(camposConError(peticion("ED", "1", "null", "1"))).containsExactly("valorMatricula");
    }

    @Test
    @DisplayName("10.4: un cuerpo vacío informa todos los campos obligatorios")
    void todosLosErroresJuntos() throws Exception {
        assertThat(camposConError("{}")).containsExactly("fechaRadicacion", "motivo", "fechaAfiliacion",
                "saldoDisponible", "valorEmbargos", "montoSolicitado");
    }

    private SolicitudRetiro leer(String cuerpo) throws Exception {
        return LectorSolicitud.leer(json.readTree(cuerpo));
    }

    private List<String> camposConError(String cuerpo) throws Exception {
        var nodo = json.readTree(cuerpo);
        var error = catchThrowableOfType(() -> LectorSolicitud.leer(nodo), PeticionInvalidaException.class);
        return error.errores().stream().map(ErrorCampo::campo).toList();
    }

    private static String peticion(String motivo, String saldo, String matricula, String solicitado) {
        return """
                {"fechaRadicacion": "2026-03-10", "motivo": "%s", "fechaAfiliacion": "2019-05-20",
                 "saldoDisponible": %s, "valorEmbargos": 0, "valorMatricula": %s, "montoSolicitado": %s}
                """.formatted(motivo, saldo, matricula, solicitado);
    }
}
