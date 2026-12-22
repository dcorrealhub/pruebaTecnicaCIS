package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import com.jayway.jsonpath.JsonPath;

/** Contrato HTTP de la spec §5. Datos ficticios. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SimulacionApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void creaUnaSimulacionYLaPermiteConsultar() throws Exception {
        String cuerpo = enviar(peticion())
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(RUTA)))
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.montoAprobado").value(123456))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-06-10"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(cuerpo, "$.id");

        mvc.perform(get(RUTA + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("VI"))
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.montoAprobado").value(123456))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-06-10"))
                .andExpect(content().string(not(containsString("saldoDisponible"))));
    }

    @ParameterizedTest
    @CsvSource({"montoSolicitado, 0, R04", "montoSolicitado, -5, R04", "motivo, \"XX\", R01",
            "valorEmbargos, 987654321, R03"})
    void unRechazoDeNegocioRespondeCreado(String campo, String valor, String codigo) throws Exception {
        Map<String, String> peticion = peticion();
        peticion.put(campo, valor);

        enviar(peticion)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0));
    }

    @ParameterizedTest
    @CsvSource({
            "saldoDisponible, -1",
            "valorEmbargos,   -1",
            "valorMatricula,  -1",
            "saldoDisponible, 1e1000000000",
            "saldoDisponible, 1e2147483647",
            "valorEmbargos,   1e2147483647",
            "valorMatricula,  1e2147483647",
            "montoSolicitado, 1e2147483647",
            "motivo,          \"\\u0000\"",
            "motivo,          \"\\ud800\"",
            "fechaRadicacion, 20249",
            "fechaRadicacion, '[2025,6,10]'",
            "fechaAfiliacion, 18276",
            "montoSolicitado, 10.5",
            "motivo,          \"ABC\"",
            "motivo,          null",
            "fechaRadicacion, \"+999999999-12-31\"",
            "fechaAfiliacion, \"no-es-fecha\""
    })
    void unaEntradaConFormatoInvalidoRespondeErrorGenericoYNoPersiste(String campo, String valor) throws Exception {
        Map<String, String> peticion = peticion();
        peticion.put(campo, valor);
        long antes = simulacionesGuardadas();

        enviar(peticion)
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"mensaje\":\"La solicitud no es válida\"}", true));

        assertThat(simulacionesGuardadas()).isEqualTo(antes);
    }

    @Test
    void unaSimulacionInexistenteRespondeR99() throws Exception {
        mvc.perform(get(RUTA + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @Test
    void unIdentificadorMalFormadoRespondeErrorGenerico() throws Exception {
        mvc.perform(get(RUTA + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("abc"))));
    }

    @Test
    void sinCalendarioParaElAnioRespondeErrorExplicito() throws Exception {
        Map<String, String> peticion = peticion();
        peticion.put("fechaRadicacion", "\"2028-03-27\"");
        long antes = simulacionesGuardadas();

        enviar(peticion)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().string(not(containsString("2028"))));

        assertThat(simulacionesGuardadas()).isEqualTo(antes);
    }

    @Test
    void losLogsNoContienenSaldosNiMontos(CapturedOutput salida) throws Exception {
        enviar(peticion()).andExpect(status().isCreated());

        assertThat(salida.getAll()).contains("creada con código A00")
                .doesNotContain("987654.32")
                .doesNotContain("123456");
    }

    @Test
    void unClienteQueNoAceptaJsonNoCreaLaSimulacion() throws Exception {
        long antes = simulacionesGuardadas();

        mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_XML)
                        .content(json(peticion())))
                .andExpect(status().isNotAcceptable());

        assertThat(simulacionesGuardadas()).isEqualTo(antes);
    }

    @Test
    void hastaElDiaDeCorteUnaFechaSinCalendarioSeValoraElMismoDia() throws Exception {
        Map<String, String> peticion = peticion();
        peticion.put("fechaRadicacion", "\"2028-03-10\"");

        enviar(peticion)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.fechaValoracion").value("2028-03-10"));
    }

    private static Map<String, String> peticion() {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("fechaRadicacion", "\"2025-06-10\"");
        campos.put("motivo", "\"VI\"");
        campos.put("fechaAfiliacion", "\"2020-01-15\"");
        campos.put("saldoDisponible", "987654.32");
        campos.put("valorEmbargos", "0");
        campos.put("valorMatricula", "0");
        campos.put("montoSolicitado", "123456");
        return campos;
    }

    private ResultActions enviar(Map<String, String> campos) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(json(campos)));
    }

    private static String json(Map<String, String> campos) {
        return campos.entrySet().stream()
                .map(campo -> "\"" + campo.getKey() + "\":" + campo.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    private long simulacionesGuardadas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion").query(Long.class).single();
    }
}
