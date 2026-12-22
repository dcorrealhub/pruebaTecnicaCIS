package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

@ExtendWith(OutputCaptureExtension.class)
class ManejadorDeErroresTest {

    @Test
    void unErrorDeSpringCon5xxRegistraSoloElTipo(CapturedOutput salida) throws Exception {
        var error = new HttpMessageNotWritableException("detalle-que-no-debe-salir");

        var respuesta = new ManejadorDeErrores()
                .handleException(error, new ServletWebRequest(new MockHttpServletRequest()));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(salida.getAll())
                .contains(HttpMessageNotWritableException.class.getName())
                .doesNotContain("detalle-que-no-debe-salir");
    }
}
