package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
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

/** Contrato HTTP de la spec, de extremo a extremo: web, casos de uso, dominio y base de datos. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SimulacionesApiTest {

    private static final String URL = "/api/v1/retiros-parciales/simulaciones";
    private static final String C024 = """
            {"fechaRadicacion": "2026-04-30", "motivo": "VI", "fechaAfiliacion": "2015-01-01",
             "saldoDisponible": 1000000.00, "valorEmbargos": 0, "montoSolicitado": 950000}""";
    private static final String C034 = """
            {"fechaRadicacion": "2025-08-08", "motivo": "VI", "fechaAfiliacion": "2010-01-01",
             "saldoDisponible": 129823063.35, "valorEmbargos": 214520042.24, "montoSolicitado": 2612000}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient jdbc;

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private int guardadas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion_retiro").query(Integer.class).single();
    }

    /** Solicitud válida con un campo cambiado; {@code null} lo quita. */
    private static String con(String campo, String valor) {
        String sin = C024.replaceAll("\"" + campo + "\": (\"[^\"]*\"|[^,}]+),?", "");
        return valor == null ? sin.replaceAll(",\\s*}", "}") : sin.replaceFirst("\\{", "{\"" + campo + "\": "
                + java.util.regex.Matcher.quoteReplacement(valor) + ", ").replaceAll(",\\s*}", "}");
    }

    @Test
    @Tag("RN-07")
    void simulaYConsultaElMismoResultado() throws Exception {
        var respuesta = enviar(C024).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A01"))
                .andExpect(jsonPath("$.montoAprobado").value(900000))
                .andExpect(jsonPath("$.fechaValoracion").value("2026-05-04"))
                .andExpect(jsonPath("$.reglasAplicadas[*].regla").value(
                        contains("RN-01", "RN-02", "RN-03", "RN-05", "RN-04", "RN-07", "RN-08", "RN-09")))
                .andReturn().getResponse();
        String ubicacion = respuesta.getHeader("Location");
        assertThat(ubicacion).startsWith(URL + "/");
        mvc.perform(get(ubicacion)).andExpect(status().isOk())
                .andExpect(content().json(respuesta.getContentAsString(StandardCharsets.UTF_8), true));
    }

    @Test
    @Tag("RN-03")
    void unRechazoDeNegocioRespondeCreadoYSeGuarda() throws Exception {
        int antes = guardadas();
        String ubicacion = enviar(C034).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("R03"))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$.fechaValoracion").value(nullValue()))
                .andExpect(jsonPath("$.reglasAplicadas[*].regla").value(contains("RN-01", "RN-02", "RN-03")))
                .andExpect(jsonPath("$.reglasAplicadas[0].politica").doesNotExist())
                .andExpect(jsonPath("$.reglasAplicadas[2].politica").value("RECHAZAR"))
                .andExpect(jsonPath("$.reglasAplicadas[2].detalle")
                        .value("Los embargos superan el saldo disponible en 84696978.89."))
                .andReturn().getResponse().getHeader("Location");
        assertThat(guardadas()).isEqualTo(antes + 1);
        mvc.perform(get(ubicacion)).andExpect(status().isOk()).andExpect(jsonPath("$.codigoResultado").value("R03"));
    }

    @ParameterizedTest(name = "{0} = {1} no es entrada inválida: da {2}")
    @CsvSource({"montoSolicitado, 0, R04", "montoSolicitado, -5, R04", "motivo, '\"CA\"', R01", "motivo, '\"X\"', R01",
        "fechaAfiliacion, '\"2026-04-30\"', R02"})
    void losRechazosDelLegadoNoSonErrorDeEntrada(String campo, String valor, String codigo) throws Exception {
        enviar(con(campo, valor)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo));
    }

    @ParameterizedTest(name = "{0} = {1} responde 400 y nombra el campo")
    @CsvSource(nullValues = "AUSENTE", value = {
        "fechaRadicacion, AUSENTE", "motivo, AUSENTE", "fechaAfiliacion, AUSENTE", "saldoDisponible, AUSENTE",
        "valorEmbargos, AUSENTE", "montoSolicitado, AUSENTE", "saldoDisponible, null",
        "fechaRadicacion, '\"2025-02-30\"'", "fechaRadicacion, '\"30/04/2026\"'",
        "fechaRadicacion, '\"2026-04-30T10:00:00Z\"'", "fechaRadicacion, 20000",
        "fechaAfiliacion, '\"2026-05-01\"'",
        "motivo, '\"\"'", "motivo, '\"VIV\"'", "motivo, '\"\\u0000\"'",
        "saldoDisponible, -0.01", "saldoDisponible, 1.234", "saldoDisponible, 10000000000000",
        "saldoDisponible, 1E+400",
        "saldoDisponible, 1E+2147483647", "valorEmbargos, 9E+2147483647", "montoSolicitado, 1E+2147483647",
        "valorMatricula, 1E+2147483647", "saldoDisponible, 1E-2147483647", "saldoDisponible, '\"1000\"'",
        "valorEmbargos, -1", "valorMatricula, -1", "valorMatricula, 1.5", "montoSolicitado, 1.5",
        "montoSolicitado, 10000000000000", "montoSolicitado, '\"abc\"'"})
    void laEntradaInvalidaNombraElCampoYNoSeGuarda(String campo, String valor) throws Exception {
        int antes = guardadas();
        enviar(con(campo, valor)).andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores[*].campo").value(hasItem(campo)));
        assertThat(guardadas()).isEqualTo(antes);
    }

    @Test
    @Tag("RN-06")
    void laMatriculaEsObligatoriaSoloEnEducacion() throws Exception {
        enviar(con("motivo", "\"ED\"")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("valorMatricula"));
        enviar(con("motivo", "\"ED\"").replaceFirst("\\{", "{\"valorMatricula\": 300000, "))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.montoAprobado").value(300000));
    }

    @Test
    void informaTodosLosCamposInvalidosALaVez() throws Exception {
        enviar("{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.length()").value(6));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "null", "\"texto\""})
    void unCuerpoIlegibleRespondeBadRequestSinDetallesInternos(String cuerpo) throws Exception {
        String respuesta = enviar(cuerpo).andExpect(status().isBadRequest()).andReturn().getResponse()
                .getContentAsString();
        assertThat(respuesta).doesNotContain("Exception", "jackson", "co.com", "java.");
    }

    @Test
    void laPeticionNoPuedeElegirUnaPolitica() throws Exception {
        String conPolitica = C034.replaceFirst("\\{",
                "{\"embargos\": \"LEGADO\", \"politica\": \"LEGADO\", \"retiros\": {\"reglas\": {\"embargos\": \"LEGADO\"}}, ");
        mvc.perform(post(URL + "?embargos=LEGADO&retiros.reglas.embargos=LEGADO")
                        .contentType(MediaType.APPLICATION_JSON).content(conPolitica))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.codigoResultado").value("R03"));
    }

    @Test
    @Tag("RN-11")
    void sinCalendarioResponde422EIndicaElAnioYNoGuarda() throws Exception {
        int antes = guardadas();
        enviar(con("fechaRadicacion", "\"2027-12-31\"")).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("2028")));
        assertThat(guardadas()).isEqualTo(antes);
    }

    @Test
    void consultarUnIdQueNoExisteDaR99() throws Exception {
        mvc.perform(get(URL + "/" + UUID.randomUUID())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("R99"));
    }

    @Test
    void consultarUnIdMalFormadoResponde400SinRepetirLaEntrada() throws Exception {
        String respuesta = mvc.perform(get(URL + "/no-es-un-uuid")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("id")).andReturn().getResponse().getContentAsString();
        assertThat(respuesta).doesNotContain("Exception", "java.");
    }

    @Test
    void losLogsNoIncluyenImportesNiLaSolicitud(CapturedOutput log) throws Exception {
        enviar(C034).andExpect(status().isCreated());
        enviar(con("saldoDisponible", "-77777.77")).andExpect(status().isBadRequest());
        assertThat(log.getAll()).doesNotContain("129823063", "214520042", "2612000", "77777");
    }
}
