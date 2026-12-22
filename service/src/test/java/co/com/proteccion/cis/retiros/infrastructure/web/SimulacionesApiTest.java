package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.CasosDorados;
import co.com.proteccion.cis.retiros.CasosDorados.Caso;
import co.com.proteccion.cis.retiros.CasosDorados.Salida;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("API de simulaciones")
class SimulacionesApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final String VALIDA = """
            {"fechaRadicacion": "2025-06-10", "motivo": "VI", "fechaAfiliacion": "2015-01-15",
             "saldoDisponible": 1000000.50, "valorEmbargos": 0, "valorMatricula": 0, "montoSolicitado": 987654}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private ObjectMapper json;

    @BeforeEach
    void limpiar() {
        jdbc.sql("DELETE FROM simulacion_retiro").update();
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private long guardadas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion_retiro").query(Long.class).single();
    }

    private static String con(String campo, String valor) {
        return VALIDA.replaceFirst("\"" + campo + "\": (\"[^\"]*\"|[^,}]+)", "\"" + campo + "\": " + valor);
    }

    @Test
    @DisplayName("El POST crea la simulación y el GET devuelve lo guardado")
    void crearYConsultar() throws Exception {
        var respuesta = enviar(VALIDA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.montoAprobado").value(900000))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-06-10"))
                .andReturn().getResponse();
        String id = json.readTree(respuesta.getContentAsString()).get("id").asText();
        assertThat(respuesta.getHeader("Location")).endsWith(RUTA + "/" + id);

        mvc.perform(get(RUTA + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.fechaRadicacion").value("2025-06-10"))
                .andExpect(jsonPath("$.motivo").value("VI"))
                .andExpect(jsonPath("$.fechaAfiliacion").value("2015-01-15"))
                .andExpect(jsonPath("$.saldoDisponible").value(1000000.50))
                .andExpect(jsonPath("$.valorEmbargos").value(0))
                .andExpect(jsonPath("$.valorMatricula").value(0))
                .andExpect(jsonPath("$.montoSolicitado").value(987654))
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.montoAprobado").value(900000))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-06-10"))
                .andExpect(jsonPath("$.fechaCreacion").isNotEmpty());
    }

    @ParameterizedTest(name = "{0} = {1} → {2}")
    @CsvSource({"montoSolicitado, 0, R04", "montoSolicitado, -1, R04", "motivo, \"XX\", R01", "motivo, \"CA\", R01",
        "motivo, \"vi\", R01", "valorEmbargos, 2000000, R03", "fechaAfiliacion, \"2025-01-01\", R02"})
    @DisplayName("Un rechazo de negocio responde 201, se guarda y se puede consultar")
    void rechazoDeNegocio(String campo, String valor, String codigo) throws Exception {
        String cuerpo = enviar(con(campo, valor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(content().string(containsString("\"fechaValoracion\":null")))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(get(RUTA + "/" + json.readTree(cuerpo).get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoResultado").value(codigo));
    }

    @Test
    @DisplayName("Los 200 casos dorados dan por la API lo mismo que el dominio, y quedan guardados")
    void paridadPorApi() throws Exception {
        Map<String, Salida> aceptadas = CasosDorados.diferenciasAceptadas();
        for (Caso caso : CasosDorados.leer()) {
            String cuerpo = """
                    {"fechaRadicacion": "%s", "motivo": "%s", "fechaAfiliacion": "%s", "saldoDisponible": %s,
                     "valorEmbargos": %s, "valorMatricula": %s, "montoSolicitado": %s}""".formatted(
                    caso.fechaRadicacion(), caso.motivo(), caso.fechaAfiliacion(), caso.saldo(), caso.embargos(),
                    caso.matricula(), caso.monto());
            JsonNode creada = json.readTree(enviar(cuerpo).andReturn().getResponse().getContentAsString());
            JsonNode leida = json.readTree(mvc.perform(get(RUTA + "/" + creada.path("id").asText())).andReturn()
                    .getResponse().getContentAsString());
            Salida esperada = aceptadas.getOrDefault(caso.id(), caso.dorado());

            assertThat(salida(creada)).as("POST " + caso.id()).isEqualTo(esperada);
            assertThat(salida(leida)).as("GET " + caso.id()).isEqualTo(esperada);
        }
        assertThat(guardadas()).isEqualTo(200);
    }

    private static Salida salida(JsonNode nodo) {
        return new Salida(nodo.path("codigoResultado").asText(), nodo.path("montoAprobado").asText(),
                nodo.path("fechaValoracion").isNull() ? "" : nodo.path("fechaValoracion").asText());
    }

    static Stream<String> campos() {
        return Stream.of("fechaRadicacion", "motivo", "fechaAfiliacion", "saldoDisponible", "valorEmbargos",
                "valorMatricula", "montoSolicitado");
    }

    @ParameterizedTest
    @MethodSource("campos")
    @DisplayName("Un campo nulo o ausente responde 400 e indica cuál es")
    void campoObligatorio(String campo) throws Exception {
        for (String cuerpo : new String[] {con(campo, "null"), VALIDA.replace(campo, "otro")}) {
            enviar(cuerpo)
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.errores[0].campo").value(campo))
                    .andExpect(jsonPath("$.errores[0].mensaje").value("es obligatorio"));
        }
        assertThat(guardadas()).isZero();
    }

    @ParameterizedTest(name = "{0} = {1}")
    @CsvSource(quoteCharacter = '`', value = {
        "fechaRadicacion, \"2025-02-30\"", "fechaRadicacion, \"10/06/2025\"", "fechaRadicacion, \"2025-06-10T10:00:00\"",
        "fechaRadicacion, 20250610", "fechaRadicacion, `[2025,6,10]`", "fechaRadicacion, \"\"",
        "fechaAfiliacion, \"0000-01-01\"", "fechaAfiliacion, \"+10000-01-01\"", "fechaAfiliacion, true",
        "motivo, \"\"", "motivo, \"  \"", "motivo, \"VIV\"", "motivo, \"V\\u0000\"", "motivo, 12", "motivo, true",
        "motivo, `[\"VI\"]`",
        "saldoDisponible, \"1000\"", "saldoDisponible, \"\"", "saldoDisponible, -0.01", "saldoDisponible, 1.001",
        "saldoDisponible, 10000000000000", "saldoDisponible, true", "saldoDisponible, `{}`",
        "valorEmbargos, -1", "valorEmbargos, 0.001", "valorEmbargos, \"abc\"",
        "valorMatricula, -1", "valorMatricula, 1.5",
        "montoSolicitado, 1.5", "montoSolicitado, 10000000000000", "montoSolicitado, 1E+2147483647",
        "montoSolicitado, \"500\""})
    @DisplayName("Un tipo o formato inesperado responde 400, indica el campo y no guarda")
    void formatoInvalido(String campo, String valor) throws Exception {
        enviar(con(campo, valor))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores[*].campo").value(hasItem(campo)));
        assertThat(guardadas()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "null", "\"texto\"", "{\"montoSolicitado\": NaN}"})
    @DisplayName("Un cuerpo que no es una solicitud responde 400 sin detalles internos")
    void cuerpoInvalido(String cuerpo) throws Exception {
        enviar(cuerpo)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("jackson"))))
                .andExpect(content().string(not(containsString("proteccion"))));
    }

    @Test
    @DisplayName("Un cuerpo o un texto demasiado grande responde 400")
    void cuerpoDemasiadoGrande() throws Exception {
        enviar(con("motivo", "\"" + "V".repeat(2_000) + "\"")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].mensaje").value("tiene un tipo o formato no válido"));
        enviar(" ".repeat(50_000) + VALIDA).andExpect(status().isBadRequest());
        assertThat(guardadas()).isZero();
    }

    @Test
    @DisplayName("Las respuestas con datos financieros no se guardan en caché")
    void sinCache() throws Exception {
        String ubicacion = enviar(VALIDA).andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(ubicacion)).andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    @DisplayName("Un tipo de contenido distinto de JSON responde 415")
    void contenidoNoSoportado() throws Exception {
        mvc.perform(post(RUTA).contentType(MediaType.TEXT_PLAIN).content(VALIDA))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    @DisplayName("Si falta el calendario de festivos responde 422 y no guarda")
    void sinCalendario() throws Exception {
        enviar(con("fechaRadicacion", "\"2027-12-31\""))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("2028")));
        assertThat(guardadas()).isZero();
    }

    @Test
    @DisplayName("Una simulación inexistente responde 404 con el código R99")
    void inexistente() throws Exception {
        mvc.perform(get(RUTA + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "123", "1-1-1-1-1", "' OR 1=1 --", "00000000-0000-0000-0000-00000000000g"})
    @DisplayName("Un id que no es un UUID canónico responde 400")
    void idInvalido(String id) throws Exception {
        mvc.perform(get(RUTA + "/{id}", id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("id"))
                .andExpect(jsonPath("$.errores[0].mensaje").value("debe ser un UUID"));
    }

    @Test
    @DisplayName("Los logs y los errores no exponen montos, saldos ni valores recibidos")
    void sinDatosSensibles(CapturedOutput salida) throws Exception {
        enviar(VALIDA).andExpect(status().isCreated());
        enviar(con("motivo", "\"SECRETO\"")).andExpect(content().string(not(containsString("SECRETO"))));
        enviar(con("saldoDisponible", "\"555444333\"")).andExpect(content().string(not(containsString("555444333"))));

        assertThat(salida.getAll()).contains("creada con código A01")
                .doesNotContain("987654", "1000000.5", "900000", "SECRETO", "555444333");
    }
}
