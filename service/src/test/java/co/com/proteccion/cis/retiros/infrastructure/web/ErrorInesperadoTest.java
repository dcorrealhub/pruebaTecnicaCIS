package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Un fallo interno no revela SQL ni datos, ni en la respuesta ni en el log. */
@ExtendWith(OutputCaptureExtension.class)
class ErrorInesperadoTest {

    @Test
    void responde500SinDetalles(CapturedOutput log) throws Exception {
        var consultar = new ConsultarSimulacionHandler(id -> {
            throw new DataIntegrityViolationException("INSERT INTO simulacion_retiro ... saldo 129823063.35");
        });
        var mvc = MockMvcBuilders.standaloneSetup(new ConsultaSimulacionController(consultar))
                .setControllerAdvice(new ManejadorErrores()).build();

        String respuesta = mvc.perform(get("/api/v1/retiros-parciales/simulaciones/" + UUID.randomUUID()))
                .andExpect(status().isInternalServerError()).andReturn().getResponse().getContentAsString();

        assertThat(respuesta).contains("Error interno").doesNotContain("INSERT", "129823063", "Exception");
        assertThat(log.getAll()).contains("DataIntegrityViolationException").doesNotContain("INSERT", "129823063");
    }
}
