package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class ErrorInesperadoApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockBean
    private SimularRetiroHandler handler;

    @Test
    void devuelve500GenericoSinFiltrarElMensaje(CapturedOutput salida) throws Exception {
        when(handler.ejecutar(any())).thenThrow(new IllegalStateException("INSERT saldo=7654321",
                new IllegalArgumentException("documento=99887766")));

        String cuerpo = mvc.perform(post("/api/v1/retiros-parciales/simulaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fechaRadicacion":"2026-03-10","motivo":"VI","fechaAfiliacion":"2020-01-01",
                                 "saldoDisponible":1000,"valorEmbargos":0,"valorMatricula":0,"montoSolicitado":500}
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        String correlacion = json.readTree(cuerpo).get("correlacion").asText();
        assertThat(cuerpo).doesNotContain("7654321", "99887766", "INSERT", "IllegalState", "IllegalArgument");
        assertThat(salida).contains(correlacion, IllegalStateException.class.getName(),
                        "causaRaiz=" + IllegalArgumentException.class.getName(),
                        "at " + ErrorInesperadoApiTest.class.getName())
                .doesNotContain("7654321", "99887766");
    }
}
