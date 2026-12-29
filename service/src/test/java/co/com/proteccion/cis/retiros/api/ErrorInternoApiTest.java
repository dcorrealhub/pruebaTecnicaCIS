package co.com.proteccion.cis.retiros.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;

import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;

@ExtendWith(OutputCaptureExtension.class)
class ErrorInternoApiTest extends ApiTest {

    @MockBean
    private RegistroSimulaciones registro;

    @Test
    @DisplayName("500 con una referencia, sin SQL ni datos en la respuesta o en el log")
    void errorInesperado(CapturedOutput log) throws Exception {
        doThrow(new DataIntegrityViolationException("INSERT INTO simulacion_retiro saldo 7654321.50"))
                .when(registro).guardar(any());

        String respuesta = simular("afiliado", SOLICITUD)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.referencia").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain("INSERT", "7654321", "Exception");
        assertThat(log).contains("Error inesperado", "DataIntegrityViolationException")
                .doesNotContain("INSERT INTO simulacion_retiro", "7654321");
    }
}
