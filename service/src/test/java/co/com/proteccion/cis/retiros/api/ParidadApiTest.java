package co.com.proteccion.cis.retiros.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Recorre los casos dorados por la API: simula, guarda, consulta y compara lo leído con el legado. */
class ParidadApiTest extends ApiTest {

    private static final Path DORADOS = Path.of("..", "golden", "casos.csv");
    private static final int TOTAL_CASOS = 200;

    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("Los 200 casos dorados coinciden al simular y al consultar")
    void paridadPorLaApi() throws Exception {
        List<String> lineas = Files.readAllLines(DORADOS, StandardCharsets.UTF_8);
        List<String> esperados = new ArrayList<>();
        List<String> simulados = new ArrayList<>();
        List<String> consultados = new ArrayList<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] c = linea.split(",", -1);
            esperados.add(String.join(",", c[0], c[8], c[9], c[10]));

            Map<String, Object> simulacion = leer(mvc.perform(post(RUTA).with(asesor())
                    .contentType(MediaType.APPLICATION_JSON).content(cuerpo(c))).andReturn().getResponse().getContentAsString());
            simulados.add(describir(c[0], simulacion));
            String id = (String) simulacion.get("id");
            consultados.add(describir(
                    c[0], leer(mvc.perform(get(RUTA + "/{id}", id).with(asesor())).andReturn().getResponse().getContentAsString())));
        }

        assertThat(esperados).hasSize(TOTAL_CASOS);
        assertThat(simulados).containsExactlyElementsOf(esperados);
        assertThat(consultados).containsExactlyElementsOf(esperados);
    }

    /** Evita calcular 400 veces el hash de la contraseña; SimulacionesApiTest prueba la autenticación real. */
    private static RequestPostProcessor asesor() {
        return user("asesor").roles("ASESOR");
    }

    private static String cuerpo(String[] c) {
        return """
                {"fechaRadicacion": "%s", "motivo": "%s", "fechaAfiliacion": "%s", "saldoDisponible": %s,
                 "valorEmbargos": %s, "valorMatricula": %s, "montoSolicitado": %s}"""
                .formatted(c[1], c[2], c[3], c[4], c[5], c[6], c[7]);
    }

    private Map<String, Object> leer(String cuerpo) throws Exception {
        return json.readerFor(new TypeReference<Map<String, Object>>() { })
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .readValue(cuerpo);
    }

    private static String describir(String caso, Map<String, Object> r) {
        Object fecha = r.get("fechaValoracion");
        String monto = new BigDecimal(String.valueOf(r.get("montoAprobado"))).toPlainString();
        return String.join(",", caso, (String) r.get("codigoResultado"), monto, fecha == null ? "" : (String) fecha);
    }
}
