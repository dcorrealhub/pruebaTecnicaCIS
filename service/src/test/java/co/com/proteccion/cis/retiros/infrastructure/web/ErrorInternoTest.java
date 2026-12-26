package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.Fuentes;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(OutputCaptureExtension.class)
class ErrorInternoTest {

    @Test
    @DisplayName("Sección 5.3: un fallo interno es un 500 genérico; el log dice qué y dónde, sin el mensaje")
    void falloInterno(CapturedOutput salida) throws Exception {
        SimularRetiroHandler handler = new SimularRetiroHandler(new SimuladorRetiro(), Fuentes::calendario, s -> {
            throw new DataIntegrityViolationException("INSERT INTO simulacion_retiro (1000.00, 7654321)");
        }, Clock.systemUTC());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SimularRetiroController(handler))
                .setControllerAdvice(new ManejadorErrores()).build();

        String cuerpo = mvc.perform(post("/api/v1/retiros-parciales/simulaciones").contentType(APPLICATION_JSON)
                        .content("""
                                {"fechaRadicacion": "2026-03-10", "motivo": "VI", "fechaAfiliacion": "2020-01-01",
                                 "saldoDisponible": 1000.00, "valorEmbargos": 0, "montoSolicitado": 7654321}"""))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        assertThat(cuerpo).doesNotContain("INSERT", "7654321", "xception", "simulacion_retiro");
        assertThat(salida).contains("DataIntegrityViolationException", "SimularRetiroHandler")
                .doesNotContain("INSERT", "7654321");
    }
}
