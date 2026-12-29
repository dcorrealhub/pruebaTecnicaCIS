package co.com.proteccion.cis.retiros.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/** Base de las pruebas de la API completa: seguridad HTTP Basic, casos de uso y base de datos. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTest {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    static final String SOLICITUD = """
            {"fechaRadicacion": "2026-03-10", "motivo": "VI", "fechaAfiliacion": "2020-01-01",
             "saldoDisponible": 7654321.50, "valorEmbargos": 1234.25, "montoSolicitado": 500000}""";

    private static final String CLAVE = UUID.randomUUID().toString();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @DynamicPropertySource
    static void claves(DynamicPropertyRegistry propiedades) {
        for (String usuario : new String[] {"AFILIADO", "AFILIADO2", "ASESOR", "AUDITOR"}) {
            propiedades.add("DEMO_" + usuario + "_PASSWORD", () -> CLAVE);
        }
    }

    ResultActions simular(String usuario, String cuerpo) throws Exception {
        return mvc.perform(como(usuario, post(RUTA)).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    ResultActions consultar(String usuario, String id) throws Exception {
        return mvc.perform(como(usuario, get(RUTA + "/{id}", id)));
    }

    String crear(String usuario) throws Exception {
        return JsonPath.read(simular(usuario, SOLICITUD).andReturn().getResponse().getContentAsString(), "$.id");
    }

    long guardadas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion_retiro").query(Long.class).single();
    }

    static MockHttpServletRequestBuilder como(String usuario, MockHttpServletRequestBuilder peticion) {
        return usuario == null ? peticion : peticion.with(httpBasic(usuario, CLAVE));
    }
}
