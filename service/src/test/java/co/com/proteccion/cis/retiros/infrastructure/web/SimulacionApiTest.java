package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulacionApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    /** Solicitud aprobable; saldo y embargos con dígitos reconocibles. */
    private static Map<String, Object> solicitud() {
        return new LinkedHashMap<>(Map.of(
                "fechaRadicacion", "2026-03-10",
                "motivo", "VI",
                "fechaAfiliacion", "2020-01-01",
                "saldoDisponible", 7654321.55,
                "valorEmbargos", 1234.77,
                "valorMatricula", 0,
                "montoSolicitado", 500));
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private ResultActions enviar(String campo, Object valor) throws Exception {
        Map<String, Object> solicitud = solicitud();
        solicitud.put(campo, valor);
        return enviar(json.writeValueAsString(solicitud));
    }

    private static ResultActions problema(ResultActions respuesta, int estado) throws Exception {
        return respuesta.andExpect(status().is(estado))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void apruebaYPermiteConsultarElMismoCuerpo() throws Exception {
        var creada = enviar("montoSolicitado", new java.math.BigDecimal("1E3"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("A00"))
                .andExpect(jsonPath("$.montoAprobado").value(1000))
                .andExpect(jsonPath("$.montoSolicitado").value(1000))
                .andExpect(jsonPath("$.fechaValoracion").value("2026-03-10"))
                .andReturn().getResponse();
        String id = json.readTree(creada.getContentAsString()).get("id").asText();

        assertThat(creada.getHeader("Location")).isEqualTo(RUTA + "/" + id);
        assertThat(creada.getContentAsString())
                .doesNotContain("saldo", "embargo", "7654321", "1234.77");
        mvc.perform(get(creada.getHeader("Location")))
                .andExpect(status().isOk())
                .andExpect(content().json(creada.getContentAsString(), true));
    }

    @ParameterizedTest
    @CsvSource({"motivo, CA, R01", "saldoDisponible, 1234.77, R03", "montoSolicitado, -50000, R04"})
    void rechazosDeNegocioCreanSimulacionSinFecha(String campo, String valor, String codigo) throws Exception {
        String cuerpo = enviar(campo, valor)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andReturn().getResponse().getContentAsString();

        assertThat(json.readTree(cuerpo).get("fechaValoracion").isNull()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"fechaRadicacion", "motivo", "fechaAfiliacion", "saldoDisponible", "valorEmbargos",
            "valorMatricula", "montoSolicitado"})
    void campoAusente(String campo) throws Exception {
        Map<String, Object> solicitud = solicitud();
        solicitud.remove(campo);

        problema(enviar(json.writeValueAsString(solicitud)), 400)
                .andExpect(jsonPath("$.errores.length()").value(1))
                .andExpect(jsonPath("$.errores[0].campo").value(campo))
                .andExpect(jsonPath("$.errores[0].mensaje").value("es obligatorio"));
    }

    @ParameterizedTest
    @CsvSource({
        "saldoDisponible, -987.65",
        "valorEmbargos, 1.234",
        "saldoDisponible, 1E2147483647",
        "valorMatricula, 98765.5",
        "montoSolicitado, 98765.5",
        "montoSolicitado, 1E2147483647",
        "motivo, XYZ",
        "motivo, 'V\u0000'",
        "fechaRadicacion, +999999-01-01",
        "fechaAfiliacion, 0000-01-01",
    })
    void campoInvalidoSinEcoDelValor(String campo, String valor) throws Exception {
        String cuerpo = problema(enviar(campo, valor), 400)
                .andExpect(jsonPath("$.errores[0].campo").value(campo))
                .andReturn().getResponse().getContentAsString();

        assertThat(cuerpo).doesNotContain(valor);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"fechaRadicacion\":\"2025-02-30\"}",
        "{\"montoSolicitado\":\"secreto98765\"}",
        "{\"motivo\":\"secreto98765",
    })
    void jsonOFechaMalFormadosSinDetallesInternos(String cuerpo) throws Exception {
        String respuesta = problema(enviar(cuerpo), 400)
                .andExpect(jsonPath("$.detail").value("No se pudo procesar la solicitud."))
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain("2025-02-30", "secreto98765", "jackson", "Exception");
    }

    @Test
    void inexistenteDa404SinEco() throws Exception {
        for (String id : new String[] {UUID.randomUUID().toString(), "inexistente"}) {
            String cuerpo = problema(mvc.perform(get(RUTA + "/" + id)), 404)
                    .andReturn().getResponse().getContentAsString();

            assertThat(cuerpo).doesNotContain(id);
        }
    }

    @Test
    void acceptIncompatibleDa406SinPersistir() throws Exception {
        String contar = "SELECT COUNT(*) FROM simulacion";
        Integer antes = jdbc.queryForObject(contar, Integer.class);

        problema(mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).accept(MediaType.TEXT_PLAIN)
                .content(json.writeValueAsString(solicitud()))), 406);

        assertThat(jdbc.queryForObject(contar, Integer.class)).isEqualTo(antes);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "fechaRadicacion | 0",
        "fechaRadicacion | \"2026-03-10T23:59:00Z\"",
        "fechaRadicacion | [2026,3,10]",
        "fechaAfiliacion | 0",
        "fechaAfiliacion | \"2020-01-01T23:59:00Z\"",
        "fechaAfiliacion | [2020,1,1]",
    })
    void fechaQueNoEsTextoIsoDa400(String campo, String valorJson) throws Exception {
        problema(enviar(campo, json.readTree(valorJson)), 400);
    }

    @Test
    void sinCalendarioDa422() throws Exception {
        problema(enviar("fechaRadicacion", "2027-12-31"), 422)
                .andExpect(jsonPath("$.detail").value(
                        "No hay calendario de festivos para calcular la fecha de valoración de esta solicitud."));
    }
}
