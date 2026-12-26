package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import java.sql.SQLException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class ErrorInesperadoTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final BadSqlGrammarException FALLO = new BadSqlGrammarException("tarea",
            "INSERT INTO simulacion_retiro VALUES (87654321.10)", new SQLException("Failing row contains (87654321.10)"));

    @Autowired
    private MockMvc mvc;
    @MockBean
    private RepositorioSimulaciones repositorio;
    @MockBean
    private ConsultaSimulaciones consulta;

    @Test
    @DisplayName("C-15: un fallo al guardar responde 500 genérico, sin datos ni SQL en la respuesta y los logs")
    void falloAlGuardar(CapturedOutput salida) throws Exception {
        doThrow(FALLO).when(repositorio).guardar(any());

        verificarErrorGenerico(post(RUTA).contentType(MediaType.APPLICATION_JSON).content("""
                {"fechaRadicacion": "2026-03-10", "motivo": "VI", "fechaAfiliacion": "2019-05-20",
                 "saldoDisponible": 87654321.10, "valorEmbargos": 0, "montoSolicitado": 87654321}"""),
                salida, "SimularRetiroHandler.ejecutar");
    }

    @Test
    @DisplayName("C-15: un fallo al consultar responde 500 genérico, no 404")
    void falloAlConsultar(CapturedOutput salida) throws Exception {
        doThrow(FALLO).when(consulta).buscar(any());

        verificarErrorGenerico(get(RUTA + "/00000000-0000-4000-8000-000000000001"),
                salida, "ConsultarSimulacionHandler.ejecutar");
    }

    private void verificarErrorGenerico(RequestBuilder peticion, CapturedOutput salida, String lugar) throws Exception {
        int antes = salida.getAll().length();

        mvc.perform(peticion)
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("""
                        {
                          "title": "Error interno",
                          "status": 500,
                          "detail": "Ocurrió un error inesperado. La petición no se pudo completar."
                        }""", true));

        assertThat(salida.getAll().substring(antes))
                .contains("BadSqlGrammarException", "java.sql.SQLException", lugar)
                .doesNotContain("87654321", "INSERT", "simulacion_retiro", "Failing row");
    }
}
