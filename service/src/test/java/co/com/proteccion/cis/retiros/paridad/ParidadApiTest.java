package co.com.proteccion.cis.retiros.paridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Los 200 casos dorados de extremo a extremo: POST, reglas, base de datos (H2) y GET. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ParidadApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final Path RESULTADOS = Path.of("target", "paridad", "resultados-api.csv");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("Paridad por la API: los 200 casos coinciden en código, monto y fecha, salvo diferencias aprobadas")
    void paridad() throws Exception {
        List<Map<String, String>> casos = ParidadCasosDoradosTest.leerCasos();
        assertThat(casos).hasSize(200);

        Map<String, String> noAdmitidos = new TreeMap<>();
        Map<String, String> diferencias = new TreeMap<>();
        List<String> resultados = new ArrayList<>(List.of("caso_id,codigo,monto_aprobado,fecha_valoracion"));
        for (Map<String, String> caso : casos) {
            String id = caso.get("caso_id");
            var creada = mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo(caso)))
                    .andReturn().getResponse();
            if (creada.getStatus() != 201) {
                noAdmitidos.put(id, creada.getStatus() + " " + creada.getContentAsString());
                continue;
            }
            var consultada = mvc.perform(get(creada.getHeader("Location"))).andReturn().getResponse();
            assertThat(consultada.getContentAsString()).as("GET de " + id).isEqualTo(creada.getContentAsString());

            JsonNode resultado = json.readTree(creada.getContentAsString());
            String obtenido = String.join(",", resultado.get("codigoResultado").textValue(),
                    resultado.get("montoAprobado").asText(),
                    resultado.get("fechaValoracion").isNull() ? "" : resultado.get("fechaValoracion").textValue());
            String esperado = String.join(",", caso.get("esperado_codigo"),
                    caso.get("esperado_monto_aprobado"), caso.get("esperado_fecha_valoracion"));
            resultados.add(id + "," + obtenido);
            if (!esperado.equals(obtenido)) {
                diferencias.put(id, "esperado [%s], obtenido [%s]".formatted(esperado, obtenido));
            }
        }
        Files.createDirectories(RESULTADOS.getParent());
        Files.write(RESULTADOS, resultados);

        assertThat(noAdmitidos).as("Casos dorados que la API no admite").isEmpty();
        assertThat(diferencias.keySet())
                .as("Casos que difieren, frente a los aprobados en reports/paridad.md. Detalle: %s", diferencias)
                .isEqualTo(ParidadCasosDoradosTest.casosAprobados());
    }

    /** Los números van tal como están en el CSV, sin convertirlos antes. */
    private static String cuerpo(Map<String, String> caso) {
        return """
                {"fechaRadicacion": "%s", "motivo": "%s", "fechaAfiliacion": "%s", "saldoDisponible": %s,
                 "valorEmbargos": %s, "valorMatricula": %s, "montoSolicitado": %s}
                """.formatted(caso.get("fecha_radicacion"), caso.get("motivo"), caso.get("fecha_afiliacion"),
                caso.get("saldo_disponible"), caso.get("valor_embargos"), caso.get("valor_matricula"),
                caso.get("monto_solicitado"));
    }
}
