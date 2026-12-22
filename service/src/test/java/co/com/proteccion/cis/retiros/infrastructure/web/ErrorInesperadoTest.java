package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Errores inesperados")
class ErrorInesperadoTest {

    @Test
    @DisplayName("Responde 500 genérico y no registra el mensaje original, que puede traer datos")
    void errorInterno(CapturedOutput salida) throws Exception {
        var handler = mock(ConsultarSimulacionHandler.class);
        when(handler.ejecutar(any())).thenThrow(new IllegalStateException("Failing row contains (987654)",
                new SQLException("Failing row contains (987654)", "23514")));
        var mvc = MockMvcBuilders.standaloneSetup(new SimulacionConsultaController(handler))
                .setControllerAdvice(new ManejadorErrores()).build();

        var respuesta = mvc.perform(get("/api/v1/retiros-parciales/simulaciones/" + UUID.randomUUID()))
                .andReturn().getResponse();

        assertThat(respuesta.getStatus()).isEqualTo(500);
        assertThat(respuesta.getContentAsString()).doesNotContain("987654", "IllegalState");
        assertThat(salida.getAll()).contains("IllegalStateException", "SQLException", "23514").doesNotContain("987654");
    }
}
