package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/** Contrato HTTP de la sección 6 de spec/spec.md, con el contexto completo y la base de datos de pruebas. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SimulacionesApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final String C001 = """
            {"fechaRadicacion": "2025-09-24", "motivo": "VI", "fechaAfiliacion": "2009-03-28",
             "saldoDisponible": 150847591.79, "valorEmbargos": 41071678.71, "valorMatricula": 0,
             "montoSolicitado": 107668404}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JdbcClient jdbc;

    @Test
    @DisplayName("POST crea la simulación y GET devuelve la entrada y el resultado")
    void creaYConsulta() throws Exception {
        MvcResult creada = crear(C001)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.montoAprobado").value(98798322))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-09-24"))
                .andReturn();
        String id = json.readTree(creada.getResponse().getContentAsString()).get("id").asText();
        String location = creada.getResponse().getHeader("Location");
        assertThat(location).isEqualTo(RUTA + "/" + id);

        MvcResult consultada = mvc.perform(get(location)).andExpect(status().isOk()).andReturn();

        ObjectNode esperado = (ObjectNode) json.readTree(C001);
        esperado.put("id", id).put("codigoResultado", "A01").put("montoAprobado", 98798322)
                .put("fechaValoracion", "2025-09-24");
        JsonNode obtenido = json.readTree(consultada.getResponse().getContentAsString());
        assertThat(obtenido).isEqualTo(esperado);
    }

    @Test
    @DisplayName("Un rechazo también se guarda, con monto 0 y sin fecha")
    void guardaRechazos() throws Exception {
        MvcResult creada = crear(con("motivo", "\"CA\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("R01"))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$.fechaValoracion").value(nullValue()))
                .andReturn();

        mvc.perform(get(creada.getResponse().getHeader("Location")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("CA"))
                .andExpect(jsonPath("$.codigoResultado").value("R01"))
                .andExpect(jsonPath("$.fechaValoracion").value(nullValue()));
    }

    @ParameterizedTest
    @CsvSource({"VI,0,R04", "VI,-50000,R04", "CA,1000000,R01", "XX,0,R04"})
    @DisplayName("Los rechazos de negocio responden 201, no 400")
    void rechazosDeNegocio(String motivo, String monto, String codigo) throws Exception {
        ObjectNode cuerpo = (ObjectNode) json.readTree(con("montoSolicitado", monto));
        crear(cuerpo.put("motivo", motivo).toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"fechaRadicacion", "motivo", "fechaAfiliacion", "saldoDisponible", "valorEmbargos",
        "montoSolicitado"})
    @DisplayName("Un campo obligatorio ausente responde 400 y lo identifica")
    void campoObligatorioAusente(String campo) throws Exception {
        esperarError400(crear(sin(C001, campo))).andExpect(content().string(containsString(campo)));
    }

    @Test
    @DisplayName("La matrícula solo es obligatoria para ED")
    void matriculaObligatoriaSoloEnEducacion() throws Exception {
        crear(sin(C001, "valorMatricula")).andExpect(status().isCreated());
        esperarError400(crear(sin(con("motivo", "\"ED\""), "valorMatricula")))
                .andExpect(content().string(containsString("valorMatricula")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "saldoDisponible | -1",
        "saldoDisponible | 1.001",
        "saldoDisponible | 10000000000000",
        "saldoDisponible | 1E-100000000",
        "saldoDisponible | 1E+2147483647",
        "saldoDisponible | \"1000\"",
        "valorEmbargos   | \"abc\"",
        "montoSolicitado | 1.5",
        "motivo          | \"VIVIENDA\"",
        "motivo          | \"\"",
        "motivo          | \"\\u0000\"",
        "motivo          | \"\\uD800\"",
        "fechaRadicacion | \"2025-02-30\"",
        "fechaRadicacion | \"24/09/2025\"",
        "fechaRadicacion | 20000",
        "fechaRadicacion | [2025,9,24]",
        "fechaRadicacion | \"\"",
        "fechaAfiliacion | [2009,3,28]",
        "fechaRadicacion | \"+999999999-12-31\"",
        "fechaAfiliacion | \"0000-01-01\""
    })
    @DisplayName("Un formato inválido o un valor fuera de rango responde 400")
    void valorInvalido(String campo, String valor) throws Exception {
        esperarError400(crear(con(campo, valor)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "null"})
    @DisplayName("Un cuerpo que no es una solicitud responde 400")
    void cuerpoInvalido(String cuerpo) throws Exception {
        esperarError400(crear(cuerpo));
    }

    @Test
    @DisplayName("Un campo repetido o texto después del JSON responde 400 y no guarda nada")
    void jsonAmbiguo() throws Exception {
        long antes = contar();

        esperarError400(crear(C001.replaceFirst("\\{", "{\"montoSolicitado\": 1, ")));
        esperarError400(crear(C001 + " sobrante"));
        esperarError400(crear(C001 + C001));

        assertThat(contar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Un cuerpo desproporcionado responde 400 aunque el exceso esté en un campo desconocido")
    void cuerpoDemasiadoGrande() throws Exception {
        String cuerpo = C001.replaceFirst("\\{", "{\"relleno\": \"" + "x".repeat(1_000_000) + "\", ");

        esperarError400(crear(cuerpo));
    }

    @Test
    @DisplayName("La base de datos registra el momento de creación")
    void registraMomentoDeCreacion() throws Exception {
        String location = crear(C001).andReturn().getResponse().getHeader("Location");
        UUID id = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));

        OffsetDateTime creadoEn = jdbc.sql("SELECT creado_en FROM simulacion WHERE id = :id").param("id", id)
                .query((fila, numero) -> fila.getObject("creado_en", OffsetDateTime.class)).single();

        assertThat(creadoEn).isCloseTo(OffsetDateTime.now(), within(1, ChronoUnit.MINUTES));
    }

    @Test
    @DisplayName("Al crear registra el id y el código, nunca los montos")
    void registraSinMontos(CapturedOutput salida) throws Exception {
        String location = crear(C001).andReturn().getResponse().getHeader("Location");

        assertThat(salida.getAll())
                .contains("id=" + location.substring(location.lastIndexOf('/') + 1) + " codigo=A01")
                .doesNotContain("150847591", "107668404", "98798322");
    }

    @Test
    @DisplayName("Un año sin festivos cargados responde 422 y no guarda nada")
    void calendarioNoDisponible() throws Exception {
        long antes = contar();

        crear(con("fechaRadicacion", "\"2027-12-31\""))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(containsString("2028")));

        assertThat(contar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Una simulación inexistente responde 404 con R99")
    void simulacionInexistente() throws Exception {
        mvc.perform(get(RUTA + "/00000000-0000-4000-8000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-es-uuid", "1-1-1-1-1"})
    @DisplayName("Un id que no es UUID responde 400")
    void idInvalido(String id) throws Exception {
        esperarError400(mvc.perform(get(RUTA + "/" + id)));
    }

    private ResultActions crear(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private static ResultActions esperarError400(ResultActions respuesta) throws Exception {
        return respuesta.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    /** Reemplaza el valor como texto, para conservar números que Jackson normalizaría. */
    private static String con(String campo, String valor) {
        String cambiado = C001.replaceFirst("\"" + campo + "\": (\"[^\"]*\"|[^,}]+)",
                java.util.regex.Matcher.quoteReplacement("\"" + campo + "\": " + valor));
        assertThat(cambiado).isNotEqualTo(C001);
        return cambiado;
    }

    private String sin(String cuerpo, String campo) throws Exception {
        ObjectNode nodo = (ObjectNode) json.readTree(cuerpo);
        assertThat(nodo.remove(campo)).isNotNull();
        return nodo.toString();
    }

    private long contar() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion").query(Long.class).single();
    }
}
