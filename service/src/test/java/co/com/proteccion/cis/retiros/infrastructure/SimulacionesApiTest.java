package co.com.proteccion.cis.retiros.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.filter.FormContentFilter;

/** Contrato REST de la sección 5 de la spec, con la aplicación completa sobre H2. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SimulacionesApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("Sección 5.1 y 5.2: el POST responde el ejemplo C005 y el GET devuelve el mismo cuerpo")
    void creaYConsulta() throws Exception {
        MockHttpServletResponse creada = crear("""
                {"fechaRadicacion": "2025-10-09", "motivo": "VI", "fechaAfiliacion": "2018-02-09",
                 "saldoDisponible": 8805359.41, "valorEmbargos": 3094261.94, "valorMatricula": 0,
                 "montoSolicitado": 6852586}""")
                .andExpect(status().isCreated())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(13))
                .andExpect(jsonPath("$.fechaRadicacion").value("2025-10-09"))
                .andExpect(jsonPath("$.motivo").value("VI"))
                .andExpect(jsonPath("$.fechaAfiliacion").value("2018-02-09"))
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.descripcionResultado").value("Aprobado por un valor menor al solicitado"))
                .andExpect(jsonPath("$.montoAprobado").value(5139987))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-10-09"))
                .andReturn().getResponse();

        assertThat(creada.getContentAsString()).containsPattern("\"fechaCreacion\":\"[-\\d]{10}T[:\\d]{8}(\\.\\d{3})?Z\"");
        assertThat(creada.getHeader("Location")).matches(RUTA + "/[-0-9a-f]{36}");
        assertThat(consultar(creada)).isEqualTo(creada.getContentAsString());
    }

    @Test
    @DisplayName("Sección 4.1: los montos salen normalizados igual en el POST y en el GET")
    void montosNormalizados() throws Exception {
        MockHttpServletResponse creada = crear(solicitud(Map.of("saldoDisponible", "1000", "valorEmbargos", "10.550",
                "montoSolicitado", "100.0"))).andExpect(status().isCreated()).andReturn().getResponse();

        assertThat(creada.getContentAsString()).contains("\"saldoDisponible\":1000.00,", "\"valorEmbargos\":10.55,",
                "\"montoSolicitado\":100,", "\"montoAprobado\":100,");
        assertThat(consultar(creada)).isEqualTo(creada.getContentAsString());
    }

    @ParameterizedTest(name = "{0} = {1} -> {2}")
    @DisplayName("RN-13: un rechazo de negocio es 201 y también se guarda")
    @CsvSource(quoteCharacter = '`', value = {
            "motivo, \"XX\", R01",
            "motivo, \"\", R01",
            "motivo, \"  \", R01",
            "fechaAfiliacion, \"2026-01-01\", R02",
            "valorEmbargos, 1000, R03",
            "montoSolicitado, 0, R04",
            "montoSolicitado, 0E+2147483647, R04",
            "montoSolicitado, -9999999999999, R04"})
    void rechazoDeNegocio(String campo, String valor, String codigo) throws Exception {
        Map<String, String> cambios = new HashMap<>(Map.of("motivo", "\"VI\""));
        cambios.put(campo, valor);
        MockHttpServletResponse creada = crear(solicitud(cambios))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$.fechaValoracion").isEmpty())
                .andReturn().getResponse();

        assertThat(creada.getContentAsString()).contains("\"fechaValoracion\":null");
        assertThat(consultar(creada)).isEqualTo(creada.getContentAsString());
    }

    @Test
    @DisplayName("Sección 5.3: acepta el valor más grande del tipo legado y propiedades desconocidas")
    void limitesAceptados() throws Exception {
        crear(solicitud(Map.of("saldoDisponible", "9999999999999.99", "valorMatricula", "9999999999999",
                "montoSolicitado", "9999999999999", "otraPropiedad", "{\"a\": 1}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.montoAprobado").value(8999999999999L));
    }

    @ParameterizedTest(name = "matrícula {0}")
    @DisplayName("Sección 5.3: sin matrícula se toma 0 si el motivo no es ED")
    @ValueSource(strings = {"ausente", "null"})
    void matriculaOpcional(String matricula) throws Exception {
        crear(solicitud(Map.of("motivo", "\"VI\"", "valorMatricula", matricula)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.valorMatricula").value(0));
    }

    @ParameterizedTest(name = "{0} = {1}")
    @DisplayName("Sección 5.3: 400 para datos fuera del contrato, sin guardar nada")
    @CsvSource(quoteCharacter = '`', value = {
            "fechaRadicacion | ausente", "fechaRadicacion | null", "fechaRadicacion | \"\"",
            "fechaRadicacion | \"2026-03-10T00:00:00Z\"", "fechaRadicacion | 20260310",
            "fechaRadicacion | [2026,3,10]", "fechaRadicacion | \"0000-01-01\"",
            "fechaRadicacion | \"+10000-01-01\"", "fechaRadicacion | \"2026-3-1\"",
            "fechaAfiliacion | ausente", "fechaAfiliacion | \"2025-02-30\"",
            "motivo | ausente", "motivo | null", "motivo | \"VIV\"", "motivo | 12", "motivo | true",
            "motivo | \"V\\u0000\"", "motivo | \"\\n\"", "motivo | \"\\ud800\"",
            "saldoDisponible | ausente", "saldoDisponible | null", "saldoDisponible | -0.01",
            "saldoDisponible | \"1000\"", "saldoDisponible | \"\"", "saldoDisponible | true",
            "saldoDisponible | 10000000000000", "saldoDisponible | 1E+2147483647",
            "saldoDisponible | 1E+99999999999", "saldoDisponible | 1E-2147483647",
            "valorEmbargos | ausente", "valorEmbargos | 10.555", "valorEmbargos | -1",
            "valorMatricula | ausente", "valorMatricula | null", "valorMatricula | -1", "valorMatricula | 1.5",
            "montoSolicitado | ausente", "montoSolicitado | 100.5", "montoSolicitado | \"1000\"",
            "montoSolicitado | 10000000000000", "montoSolicitado | -10000000000000",
            "montoSolicitado | 1E+2147483647", "montoSolicitado | 100E+2147483647"}, delimiter = '|')
    void datoFueraDelContrato(String campo, String valor) throws Exception {
        assertErrorSinGuardar(solicitud(Map.of(campo, valor)), 400);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("Sección 5.3: 400 para un JSON mal formado o ambiguo, sin guardar nada")
    @ValueSource(strings = {"", "null", "[]", "{", "\"texto\"", "REPETIDA", "SOBRANTE"})
    void jsonNoValido(String cuerpo) throws Exception {
        String valida = solicitud(Map.of());
        assertErrorSinGuardar(switch (cuerpo) {
            case "REPETIDA" -> valida.replaceFirst("}$", ", \"montoSolicitado\": 1}");
            case "SOBRANTE" -> valida + " {}";
            default -> cuerpo;
        }, 400);
    }

    @Test
    @DisplayName("Sección 5.3: 400 para un cuerpo de más de 16 KB, aunque sobren solo propiedades desconocidas")
    void cuerpoDemasiadoGrande() throws Exception {
        Map<String, String> relleno = new HashMap<>();
        IntStream.range(0, 5000).forEach(i -> relleno.put("desconocida" + i, "0"));

        assertErrorSinGuardar(solicitud(relleno), 400);
    }

    @Test
    @DisplayName("Sección 5.3: el límite es exacto; 16.384 bytes se aceptan y 16.385 no")
    void bordeDelTamanoMaximo() throws Exception {
        int base = solicitud(Map.of("x", "\"\"")).length();

        crear(solicitud(Map.of("x", "\"" + "a".repeat(16_384 - base) + "\""))).andExpect(status().isCreated());
        assertErrorSinGuardar(solicitud(Map.of("x", "\"" + "a".repeat(16_385 - base) + "\"")), 400);
    }

    @ParameterizedTest(name = "radicada {0}")
    @DisplayName("RN-11, B15: 422 si falta el calendario, sin guardar nada")
    @ValueSource(strings = {"2022-12-30", "2027-12-31"})
    void sinCalendario(String radicacion) throws Exception {
        assertErrorSinGuardar(solicitud(Map.of("fechaRadicacion", "\"" + radicacion + "\"")), 422);
    }

    @Test
    @DisplayName("Sección 5.3: el 406 se decide antes de simular y no guarda nada")
    void formatoNoAdmitido() throws Exception {
        int antes = guardadas();

        mvc.perform(post(RUTA).contentType(APPLICATION_JSON).accept("application/xml").content(solicitud(Map.of())))
                .andExpect(status().isNotAcceptable());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @Test
    @DisplayName("RN-13: 404 con R99 si la simulación no existe")
    void noExiste() throws Exception {
        mvc.perform(get(RUTA + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @ParameterizedTest(name = "id {0}")
    @DisplayName("Sección 5.3: 400 si el identificador no es un UUID de 36 caracteres")
    @ValueSource(strings = {"abc", "1-1-1-1-1", "3f0c1f5e6c1b4b529d0e0a4f6f6f7a11", "3f0c1f5e-6c1b-4b52-9d0e-0a4f6f6f7a1g"})
    void identificadorNoValido(String id) throws Exception {
        assertProblema(mvc.perform(get(RUTA + "/" + id)), 400);
    }

    @Test
    @DisplayName("Sección 5.3: ruta, método y tipo de contenido no admitidos, sin código de resultado")
    void peticionNoAdmitida() throws Exception {
        assertProblema(mvc.perform(get("/api/v1/otra-ruta")), 404);
        assertProblema(mvc.perform(put(RUTA)), 405);
        assertProblema(mvc.perform(post(RUTA).contentType("text/plain").content("hola")), 415);
    }

    @Test
    @DisplayName("Sección 5.4: el log lleva el id y el código, nunca los montos, ni siquiera al rechazar un dato")
    void logsSinMontos(CapturedOutput salida) throws Exception {
        String ubicacion = crear(solicitud(Map.of("saldoDisponible", "7654321.09", "valorEmbargos", "1234567.89",
                "montoSolicitado", "7777777"))).andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        crear(solicitud(Map.of("saldoDisponible", "-7654321.09"))).andExpect(status().isBadRequest());
        crear(solicitud(Map.of("montoSolicitado", "\"7777777\""))).andExpect(status().isBadRequest());

        assertThat(salida).contains(ubicacion.substring(RUTA.length() + 1), "A01")
                .doesNotContain("7654321", "1234567", "7777777");
    }

    @Test
    @DisplayName("El filtro de formularios está apagado: leería cuerpos PUT, PATCH y DELETE enteros en memoria")
    void sinFiltroDeFormularios(@Autowired ApplicationContext contexto) {
        assertThat(contexto.getBeansOfType(FormContentFilter.class)).isEmpty();
    }

    @Test
    @DisplayName("Solo se expone la salud y la información de Actuator, sin detalles")
    void actuatorLimitado() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("components"))));
        mvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isNotFound());
    }

    private ResultActions crear(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(APPLICATION_JSON).content(cuerpo));
    }

    private String consultar(MockHttpServletResponse creada) throws Exception {
        return mvc.perform(get(creada.getHeader("Location"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private void assertErrorSinGuardar(String cuerpo, int estado) throws Exception {
        int antes = guardadas();
        assertProblema(crear(cuerpo), estado);
        assertThat(guardadas()).isEqualTo(antes);
    }

    /** Problema RFC 9457 sin código de resultado ni nombres internos. */
    private static void assertProblema(ResultActions respuesta, int estado) throws Exception {
        respuesta.andExpect(status().is(estado))
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(estado))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.codigoResultado").doesNotExist())
                .andExpect(content().string(not(containsString("java"))))
                .andExpect(content().string(not(containsString("xception"))));
    }

    private int guardadas() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM simulacion_retiro", Integer.class);
    }

    /** Solicitud de educación válida con los cambios indicados; "ausente" quita el campo. */
    private static String solicitud(Map<String, String> cambios) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("fechaRadicacion", "\"2026-03-10\"");
        campos.put("motivo", "\"ED\"");
        campos.put("fechaAfiliacion", "\"2020-01-01\"");
        campos.put("saldoDisponible", "1000.00");
        campos.put("valorEmbargos", "0");
        campos.put("valorMatricula", "500");
        campos.put("montoSolicitado", "100");
        campos.putAll(cambios);
        campos.values().removeIf("ausente"::equals);
        return campos.entrySet().stream().map(c -> "\"" + c.getKey() + "\": " + c.getValue())
                .collect(Collectors.joining(", ", "{", "}"));
    }
}
