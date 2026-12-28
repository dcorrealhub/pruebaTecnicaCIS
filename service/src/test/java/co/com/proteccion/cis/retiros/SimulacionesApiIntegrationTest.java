package co.com.proteccion.cis.retiros;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulacionesApiIntegrationTest {
    private static final String URL = "/api/v1/retiros-parciales/simulaciones";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void persisteConsultaYSeparaResultadoFuncionalDeErrorEstructural() throws Exception {
        MvcResult creado = mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitudJson("IT00000001", "ED")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.montoAprobado").value(1000))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-01-27"))
                .andReturn();

        String id = objectMapper.readTree(creado.getResponse().getContentAsString())
                .get("id").asText();
        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSolicitud").value("IT00000001"))
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.montoAprobado").value(1000));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitudJson("IT00000002", "XX")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("R01"))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$.fechaValoracion").doesNotExist());

        MvcResult invalid = mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idSolicitud": "IT00000003",
                                  "fechaRadicacion": "2025-01-26",
                                  "motivo": "ED",
                                  "fechaAfiliacion": "2020-01-01",
                                  "saldoDisponible": 10000.00,
                                  "valorEmbargos": 0.00,
                                  "valorMatricula": 2000.5,
                                  "montoSolicitado": 1000
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ENTRADA_INVALIDA"))
                .andReturn();
        assertFalse(invalid.getResponse().getContentAsString().isBlank());
    }

    @Test
    void consultaInexistenteEsUnErrorDeRecursoYNoUnResultadoDeNegocio() throws Exception {
        mockMvc.perform(get(URL + "/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("SIMULACION_NO_ENCONTRADA"));
    }

    @Test
    void entradasEstructuralmenteInvalidasSiempreResponden400() throws Exception {
        String base = solicitudJson("IV00000001", "ED");
        int antesIdPrincipal = cantidadPorIdSolicitud("IV00000001");
        int antesIdMotivoNul = cantidadPorIdSolicitud("IV00000002");
        String saldoExtremo = base.replace("\"saldoDisponible\": 10000.00",
                "\"saldoDisponible\": 1E+2147483647");
        String embargoExtremo = base.replace("\"valorEmbargos\": 0.00",
                "\"valorEmbargos\": 1E+2147483647");
        String matriculaExtrema = base.replace("\"valorMatricula\": 2000",
                "\"valorMatricula\": 1E+2147483647");
        String montoExtremo = base.replace("\"montoSolicitado\": 1000",
                "\"montoSolicitado\": 1E+2147483647");
        String fechaMalFormada = base.replace("2025-01-26", "2025/01/26");
        String fechaFueraDeRango = base.replace("2025-01-26", "+10000-01-26");
        String afiliacionFueraDeRango = base.replace("\"fechaAfiliacion\": \"2020-01-01\"",
                "\"fechaAfiliacion\": \"+10000-01-26\"");
        String idConNul = base.replace(
                "\"IV00000001\"",
                objectMapper.writeValueAsString("IV" + (char) 0 + "0000001"));
        String motivoConNul = solicitudJson("IV00000002", "ED").replace(
                "\"ED\"",
                objectMapper.writeValueAsString("E" + (char) 0));

        assertEntradaRechazada(saldoExtremo);
        assertEntradaRechazada(embargoExtremo);
        assertEntradaRechazada(matriculaExtrema);
        assertEntradaRechazada(montoExtremo);
        assertEntradaRechazada(fechaMalFormada);
        assertEntradaRechazada(fechaFueraDeRango);
        assertEntradaRechazada(afiliacionFueraDeRango);
        assertEntradaRechazada(idConNul);
        assertEntradaRechazada(motivoConNul);
        assertEquals(antesIdPrincipal, cantidadPorIdSolicitud("IV00000001"));
        assertEquals(antesIdMotivoNul, cantidadPorIdSolicitud("IV00000002"));
    }

    @Test
    void noExponeNiPersisteAprobacionesNoPositivasPendientes() throws Exception {
        int antes = cantidadPorIdSolicitud("IV00000003");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitudJson("IV00000003", "ED")
                                .replace("\"valorMatricula\": 2000", "\"valorMatricula\": 0")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("RESULTADO_CONTRATO_PENDIENTE"))
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("provisional")));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitudJson("IV00000004", "ED")
                                .replace("\"valorMatricula\": 2000", "\"valorMatricula\": -1")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("RESULTADO_CONTRATO_PENDIENTE"));

        assertEquals(antes, cantidadPorIdSolicitud("IV00000003"));
        assertEquals(0, cantidadPorIdSolicitud("IV00000004"));
    }

    private void assertEntradaRechazada(String json) throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ENTRADA_INVALIDA"));
    }

    private int cantidadPorIdSolicitud(String idSolicitud) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM simulaciones_retiro WHERE id_solicitud = ?",
                Integer.class,
                idSolicitud);
    }

    private String solicitudJson(String id, String motivo) {
        return """
                {
                  "idSolicitud": "%s",
                  "fechaRadicacion": "2025-01-26",
                  "motivo": "%s",
                  "fechaAfiliacion": "2020-01-01",
                  "saldoDisponible": 10000.00,
                  "valorEmbargos": 0.00,
                  "valorMatricula": 2000,
                  "montoSolicitado": 1000
                }
                """.formatted(id, motivo);
    }
}
