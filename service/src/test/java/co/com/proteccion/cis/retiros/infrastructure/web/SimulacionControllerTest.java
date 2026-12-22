package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prueba de punta a punta del API: HTTP → handlers → dominio → H2 (Flyway) y de vuelta. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulacionControllerTest {

    private static final String URL = "/api/v1/retiros-parciales/simulaciones";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private static String cuerpo(String radicacion, String motivo, String afiliacion, String saldo,
                                 String embargos, String matricula, String monto) {
        return """
                {"fechaRadicacion":"%s","motivo":"%s","fechaAfiliacion":"%s","saldoDisponible":%s,
                 "valorEmbargos":%s,"valorMatricula":%s,"montoSolicitado":%s}
                """.formatted(radicacion, motivo, afiliacion, saldo, embargos, matricula, monto);
    }

    @Test
    void simularYConsultar_casoC002_conFestivosDesdeFlyway() throws Exception {
        String respuesta = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("2025-11-26", "ED", "2018-02-15", "80326654.62", "23497585.40", "9490000", "39522000")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(URL + "/")))
                .andExpect(jsonPath("$.resultado.codigo").value("A01"))
                .andExpect(jsonPath("$.resultado.montoAprobado").value(9490000))
                .andExpect(jsonPath("$.resultado.fechaValoracion").value("2025-11-27"))
                .andReturn().getResponse().getContentAsString();

        JsonNode nodo = json.readTree(respuesta);
        mvc.perform(get(URL + "/" + nodo.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitud.motivo").value("ED"))
                .andExpect(jsonPath("$.resultado.codigo").value("A01"));
    }

    @Test
    void festivoVigenteDesdeBaseDeDatos_casoC030() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("2026-06-26", "VI", "2021-01-03", "151685991.30", "0.00", "0", "31824000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultado.codigo").value("A00"))
                .andExpect(jsonPath("$.resultado.fechaValoracion").value("2026-06-30"));
    }

    @Test
    void rechazoDeNegocioEs201ConCodigo_R04() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("2026-08-29", "VI", "2022-08-17", "67629780.03", "0.00", "0", "0")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultado.codigo").value("R04"))
                .andExpect(jsonPath("$.resultado.montoAprobado").value(0))
                .andExpect(jsonPath("$.resultado.fechaValoracion").doesNotExist());
    }

    @Test
    void montoConDecimalesEs400ConDetalleDelCampo() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("2026-03-10", "VI", "2010-01-15", "1000000", "0", "0", "1500.50")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.montoSolicitado").exists());
    }

    @Test
    void afiliacionPosteriorARadicacionEs400() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("2026-03-10", "VI", "2026-05-01", "1000000", "0", "0", "100000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.fechasCoherentes").exists());
    }

    @Test
    void campoFaltanteEs400() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"VI\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaDeIdInexistenteEs404() throws Exception {
        mvc.perform(get(URL + "/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void idQueNoEsUuidEs400() throws Exception {
        mvc.perform(get(URL + "/no-es-un-uuid")).andExpect(status().isBadRequest());
    }
}
