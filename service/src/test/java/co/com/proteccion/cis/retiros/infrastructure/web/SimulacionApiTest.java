package co.com.proteccion.cis.retiros.infrastructure.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Recorre la API completa sobre H2. Cada prueba se revierte al terminar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SimulacionApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final String SOLICITUD = """
            {"fechaRadicacion":"2026-03-10","motivo":"VI","fechaAfiliacion":"2020-01-15",
             "saldoDisponible":1000000.50,"valorEmbargos":0,"valorMatricula":0,"montoSolicitado":950000}
            """;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient jdbc;

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private long guardadas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion_retiro").query(Long.class).single();
    }

    @Test
    @DisplayName("El POST devuelve solo el id y el GET entrega el resultado")
    void simulaYConsulta() throws Exception {
        String respuesta = enviar(SOLICITUD).andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(respuesta, "$.id");

        mvc.perform(get(RUTA + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoDisponible").value(1000000.50))
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.montoAprobado").value(900000))
                .andExpect(jsonPath("$.fechaValoracion").value("2026-03-10"));
    }

    @Test
    @DisplayName("El encabezado Location lleva a la simulación creada")
    void locationEsConsultable() throws Exception {
        String location = enviar(SOLICITUD).andExpect(header().exists("Location"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"950000, 0, R04", "VI, CA, R01", "2020-01-15, 2026-01-15, R02"})
    @DisplayName("Un rechazo de negocio responde 201 y queda guardado sin fecha")
    void rechazoDeNegocioSeGuarda(String valor, String nuevo, String codigo) throws Exception {
        String location = enviar(SOLICITUD.replace(valor, nuevo)).andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location))
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$.fechaValoracion").value(nullValue()));
    }

    @ParameterizedTest
    @CsvSource({
            "'\"fechaRadicacion\":\"2026-03-10\",', '', fechaRadicacion",
            "1000000.50, -1, saldoDisponible",
            "1000000.50, 1.001, saldoDisponible",
            "1000000.50, 10000000000000, saldoDisponible",
            "'\"valorEmbargos\":0', '\"valorEmbargos\":-1', valorEmbargos",
            "'\"valorMatricula\":0', '\"valorMatricula\":-1', valorMatricula",
            "950000, 1.5, montoSolicitado",
            "1000000.50, 1E2147483647, saldoDisponible",
            "'\"valorEmbargos\":0', '\"valorEmbargos\":1E2147483647', valorEmbargos",
            "'\"valorMatricula\":0', '\"valorMatricula\":1E2147483647', valorMatricula",
            "950000, 1E2147483647, montoSolicitado",
            "950000, -1E2147483647, montoSolicitado",
            "VI, VIV, motivo",
            "VI, '', motivo",
            "2026-03-10, +12026-03-10, fechasEnRango"})
    @DisplayName("Una entrada mal formada responde 400, señala el campo y no guarda nada")
    void entradaInvalida(String valor, String nuevo, String campo) throws Exception {
        long antes = guardadas();

        enviar(SOLICITUD.replace(valor, nuevo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos", hasItem(campo)))
                .andExpect(jsonPath("$.correlacion").exists());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "", "{\"fechaRadicacion\":\"no-es-fecha\"}"})
    @DisplayName("Un JSON ilegible responde 400 sin detalles internos")
    void jsonIlegible(String cuerpo) throws Exception {
        String respuesta = enviar(cuerpo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"))
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain("no-es-fecha", "Exception", "jackson");
    }

    @Test
    @DisplayName("Un id inexistente responde 404 con R99")
    void idInexistente() throws Exception {
        mvc.perform(get(RUTA + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("R99"));
    }

    @Test
    @DisplayName("Un id que no es UUID responde 400")
    void idMalFormado() throws Exception {
        mvc.perform(get(RUTA + "/no-es-uuid")).andExpect(status().isBadRequest());
    }
}
