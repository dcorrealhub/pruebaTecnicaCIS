package co.com.proteccion.cis.retiros.paridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.infrastructure.web.SimulacionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Paridad de extremo a extremo: POST y GET de los 200 casos del golden. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ParidadApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void losDoscientosCasosPorLaApi() throws Exception {
        List<CasoGolden> casos = CasoGolden.cargar();
        Map<String, SimulacionResponse> respuestas = new LinkedHashMap<>();
        List<String> csv = new ArrayList<>(List.of("caso_id,codigo,monto_aprobado,fecha_valoracion"));
        for (CasoGolden caso : casos) {
            SimulacionResponse real = simular(caso);
            respuestas.put(caso.casoId(), real);
            csv.add(String.join(",", caso.casoId(), real.codigo(), real.montoAprobado().toPlainString(),
                    Objects.toString(real.fechaValoracion(), "")));
        }
        // Antes de afirmar, para que el comparador de paridad tenga la salida aunque haya fallos.
        Files.write(Path.of("target", "paridad-actual.csv"), csv);

        Map<String, CasoGolden.DiferenciaFecha> diferencias = new TreeMap<>();
        for (CasoGolden caso : casos) {
            SimulacionResponse real = respuestas.get(caso.casoId());
            assertThat(real.codigo()).as("código %s", caso.casoId()).isEqualTo(caso.codigo().name());
            assertThat(real.montoAprobado()).as("monto %s", caso.casoId()).isEqualByComparingTo(caso.montoAprobado());
            if (!Objects.equals(real.fechaValoracion(), caso.fechaValoracion())) {
                diferencias.put(caso.casoId(),
                        new CasoGolden.DiferenciaFecha(caso.fechaValoracion(), real.fechaValoracion()));
            }
        }
        assertThat(diferencias).containsExactlyInAnyOrderEntriesOf(CasoGolden.DIFERENCIAS_CONOCIDAS);
    }

    private SimulacionResponse simular(CasoGolden caso) throws Exception {
        var s = caso.solicitud();
        String cuerpo = json.writeValueAsString(Map.of(
                "fechaRadicacion", s.fechaRadicacion(),
                "motivo", s.motivo(),
                "fechaAfiliacion", s.fechaAfiliacion(),
                "saldoDisponible", s.saldoDisponible(),
                "valorEmbargos", s.valorEmbargos(),
                "valorMatricula", s.valorMatricula(),
                "montoSolicitado", s.montoSolicitado()));
        var creada = mvc.perform(post("/api/v1/retiros-parciales/simulaciones")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        var consultada = mvc.perform(get(creada.getHeader("Location")))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        assertThat(consultada.getContentAsString()).as("GET %s", caso.casoId())
                .isEqualTo(creada.getContentAsString());
        return json.readValue(creada.getContentAsString(), SimulacionResponse.class);
    }
}
