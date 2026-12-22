package co.com.proteccion.cis.retiros.paridad;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Envía los casos dorados a la API, lee cada resultado guardado y exige que las diferencias sean exactamente las de
 * la spec, sección 8. Escribe la salida en {@code target/paridad/obtenido.csv} para la skill {@code verificar-paridad}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ParidadLegadoTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final Path CASOS = Path.of("../golden/casos.csv");
    private static final Path OBTENIDO = Path.of("target/paridad/obtenido.csv");
    private static final int COLUMNAS_ENTRADA = 8;

    /** Lista cerrada: D1 rechaza con R03; D2 solo cambia la fecha de valoración. */
    private static final Map<String, String> DIFERENCIAS_ACEPTADAS = Map.of(
            "C034", "R03,0,",
            "C061", "R03,0,",
            "C170", "R03,0,",
            "C188", "R03,0,",
            "C024", "A01,7755000,2026-05-04",
            "C030", "A00,31824000,2026-06-30",
            "C080", "A01,17963000,2026-11-03",
            "C109", "A00,48942000,2025-07-01",
            "C115", "A01,2559000,2026-06-30");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("191 de 200 casos iguales y exactamente 9 diferencias explicadas (D1 y D2)")
    void paridadConElLegado() throws Exception {
        List<String> lineas = Files.readAllLines(CASOS);
        List<String> casos = lineas.subList(1, lineas.size());
        List<String> salida = new ArrayList<>(List.of("caso_id,codigo_resultado,monto_aprobado,fecha_valoracion"));
        Map<String, String> diferencias = new TreeMap<>();

        for (String caso : casos) {
            String[] campos = caso.split(",", COLUMNAS_ENTRADA + 1);
            String obtenido = simularYConsultar(campos);
            salida.add(campos[0] + "," + obtenido);
            if (!obtenido.equals(campos[COLUMNAS_ENTRADA])) {
                diferencias.put(campos[0], obtenido);
            }
        }
        escribir(salida);

        assertThat(casos).hasSize(200);
        assertThat(diferencias).containsExactlyInAnyOrderEntriesOf(DIFERENCIAS_ACEPTADAS);
        assertThat(casos.size() - diferencias.size()).isEqualTo(191);
    }

    private String simularYConsultar(String[] campos) throws Exception {
        String cuerpo = """
                {"fechaRadicacion":"%s","motivo":"%s","fechaAfiliacion":"%s","saldoDisponible":%s,
                 "valorEmbargos":%s,"valorMatricula":%s,"montoSolicitado":%s}
                """.formatted(campos[1], campos[2], campos[3], campos[4], campos[5], campos[6], campos[7]);
        JsonNode creada = json.readTree(mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        JsonNode guardada = json.readTree(mvc.perform(get(RUTA + "/" + creada.get("id").asText()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(guardada).as(campos[0]).isEqualTo(creada);

        JsonNode fecha = guardada.get("fechaValoracion");
        return guardada.get("codigoResultado").asText() + "," + guardada.get("montoAprobado").asText() + ","
                + (fecha.isNull() ? "" : fecha.asText());
    }

    private static void escribir(List<String> salida) throws IOException {
        Files.createDirectories(OBTENIDO.getParent());
        Files.write(OBTENIDO, salida);
    }
}
