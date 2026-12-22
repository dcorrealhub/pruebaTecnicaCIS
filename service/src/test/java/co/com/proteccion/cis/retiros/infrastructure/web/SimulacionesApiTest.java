package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato REST (spec, secciones 4 y 7) con persistencia real en H2. TRACE permite comprobar que no se filtran montos. */
@SpringBootTest(properties = {
        "logging.level.org.springframework.web=TRACE",
        "logging.level.org.springframework.jdbc=TRACE"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SimulacionesApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final String C001 = """
            {
              "fechaRadicacion": "2025-09-24",
              "motivo": "VI",
              "fechaAfiliacion": "2009-03-28",
              "saldoDisponible": 150847591.79,
              "valorEmbargos": 41071678.71,
              "valorMatricula": 0,
              "montoSolicitado": 107668404
            }
            """;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("C001: el POST responde 201 y el GET devuelve el mismo resultado")
    void simulaYConsulta() throws Exception {
        JsonNode creada = json.readTree(simular(C001)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.montoAprobado").value(98798321))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-09-24"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));

        JsonNode consultada = json.readTree(mvc.perform(get(RUTA + "/" + creada.get("id").asText()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));

        assertThat(consultada).isEqualTo(creada);
    }

    @Test
    @DisplayName("Guarda la entrada completa y la fecha de creación")
    void guardaLaEntrada() throws Exception {
        String id = json.readTree(simular(C001).andReturn().getResponse().getContentAsString()).get("id").asText();

        var fila = jdbc.sql("SELECT * FROM simulacion_retiro WHERE id = :id")
                .param("id", UUID.fromString(id)).query().singleRow();

        assertThat(fila)
                .containsEntry("motivo", "VI")
                .containsEntry("saldo_disponible", new BigDecimal("150847591.79"))
                .containsEntry("valor_embargos", new BigDecimal("41071678.71"))
                .containsEntry("valor_matricula", new BigDecimal("0"))
                .containsEntry("monto_solicitado", new BigDecimal("107668404"));
        assertThat(fila.get("fecha_radicacion")).hasToString("2025-09-24");
        assertThat(fila.get("fecha_afiliacion")).hasToString("2009-03-28");
        assertThat(fila.get("creado_en")).isNotNull();
    }

    @Test
    @DisplayName("RN-01 y RN-09: un rechazo de negocio responde 201, se guarda y se puede consultar")
    void rechazoDeNegocio() throws Exception {
        String id = json.readTree(simular(con("montoSolicitado", "0"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("R04"))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(content().string(containsString("\"fechaValoracion\":null")))
                .andReturn().getResponse().getContentAsString()).get("id").asText();

        mvc.perform(get(RUTA + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoResultado").value("R04"))
                .andExpect(jsonPath("$.fechaValoracion").value(nullValue()));
    }

    @Test
    @DisplayName("RN-02: motivo en minúscula responde 201 con R01")
    void motivoEnMinuscula() throws Exception {
        simular(con("motivo", "\"vi\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("R01"));
    }

    @ParameterizedTest(name = "{0} = {1}")
    @DisplayName("Entrada con estructura inválida: 400 y no se guarda")
    @CsvSource(delimiter = '|', quoteCharacter = '~', nullValues = "ausente", value = {
            "saldoDisponible | -0.01",
            "saldoDisponible | \"1000\"",
            "saldoDisponible | 1E+999999999",
            "valorEmbargos   | -0.01",
            "valorMatricula  | -1",
            "montoSolicitado | 0.5",
            "motivo          | ausente",
            "motivo          | null",
            "motivo          | \"\"",
            "motivo          | \"VIV\"",
            "motivo          | \"V\\u0000\"",
            "fechaRadicacion | \"2025-02-30\"",
            "fechaRadicacion | \"2025-02-03T00:00:00Z\"",
            "fechaRadicacion | 20000",
            "fechaAfiliacion | \"24/09/2009\""
    })
    void entradaInvalida(String campo, String valor) throws Exception {
        long antes = guardadas();

        simular(con(campo, valor))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertThat(guardadas()).isEqualTo(antes);
    }

    @ParameterizedTest
    @DisplayName("Un cuerpo que no es un objeto JSON responde 400")
    @ValueSource(strings = {"", "{", "null", "[]"})
    void cuerpoIlegible(String cuerpo) throws Exception {
        simular(cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("RN-08: sin calendario del año necesario responde 422 y no guarda")
    void sinCalendario() throws Exception {
        long antes = guardadas();

        simular(con("fechaRadicacion", "\"2027-12-31\"")).andExpect(status().isUnprocessableEntity());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @Test
    @DisplayName("R99: consultar una simulación inexistente responde 404")
    void consultaInexistente() throws Exception {
        mvc.perform(get(RUTA + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @ParameterizedTest
    @DisplayName("Consultar con un id mal formado responde 400")
    @ValueSource(strings = {"abc", "1-1-1-1-1"})
    void consultaConIdMalFormado(String id) throws Exception {
        mvc.perform(get(RUTA + "/" + id)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Los logs llevan id y código, nunca montos, ni siquiera en TRACE")
    void logsSinMontos(CapturedOutput salida) throws Exception {
        String id = json.readTree(simular(C001).andReturn().getResponse().getContentAsString()).get("id").asText();

        assertThat(salida).contains("id=" + id + " codigo=A01").contains("SimulacionRequest[datos omitidos]");
        assertThat(salida).doesNotContain("150847591", "41071678", "107668404", "98798321");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Un valor rechazado con 400 no aparece en los logs")
    @CsvSource(delimiter = '|', quoteCharacter = '~', value = {
            "saldoDisponible | \"73519462.85\" | 73519462",
            "valorEmbargos   | -73519462.85    | 73519462",
            "montoSolicitado | \"73519462x\"   | 73519462",
            "fechaAfiliacion | \"24/09/1987\"  | 24/09/1987"
    })
    void logsSinValoresRechazados(String campo, String literal, String valor, CapturedOutput salida)
            throws Exception {
        simular(con(campo, literal)).andExpect(status().isBadRequest());

        assertThat(salida).contains("status=400").doesNotContain(valor);
    }

    private ResultActions simular(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    /** Cambia un campo de C001 por un literal JSON; {@code null} de Java lo elimina. */
    private String con(String campo, String literal) throws Exception {
        String marca = "\"@valor@\"";
        ObjectNode cuerpo = (ObjectNode) json.readTree(C001);
        if (literal == null) {
            cuerpo.remove(campo);
            return cuerpo.toString();
        }
        cuerpo.put(campo, "@valor@");
        return cuerpo.toString().replace(marca, literal);
    }

    private long guardadas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion_retiro").query(Long.class).single();
    }
}
