package co.com.proteccion.cis.retiros.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.jayway.jsonpath.JsonPath;

class SimulacionesApiTest extends ApiTest {

    @Test
    @DisplayName("POST calcula, guarda y responde 201 con la ubicación")
    void simula() throws Exception {
        String respuesta = simular("afiliado", SOLICITUD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.descripcion").value("Aprobado por el valor solicitado"))
                .andExpect(jsonPath("$.montoAprobado").value(500000))
                .andExpect(jsonPath("$.fechaValoracion").value("2026-03-10"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(respuesta, "$.id");

        consultar("afiliado", id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.motivo").value("VI"))
                .andExpect(jsonPath("$.saldoDisponible").value(7654321.50))
                .andExpect(jsonPath("$.valorEmbargos").value(1234.25))
                .andExpect(jsonPath("$.montoSolicitado").value(500000))
                .andExpect(jsonPath("$.montoAprobado").value(500000));
    }

    @Test
    @DisplayName("POST indica dónde consultar la simulación")
    void ubicacion() throws Exception {
        var respuesta = simular("afiliado", SOLICITUD).andReturn().getResponse();

        assertThat(respuesta.getHeader("Location"))
                .isEqualTo(RUTA + "/" + JsonPath.read(respuesta.getContentAsString(), "$.id"));
    }

    @ParameterizedTest(name = "{0} por {1}: {2}")
    @CsvSource({"CA, 500000, R01", "XX, 500000, R01", "VI, 0, R04", "VI, -50000, R04", "CA, 0, R04"})
    @DisplayName("Un rechazo de negocio no es un error HTTP y queda guardado")
    void rechazoDeNegocio(String motivo, String monto, String codigo) throws Exception {
        long antes = guardadas();

        simular("afiliado", SOLICITUD.replace("\"VI\"", "\"" + motivo + "\"").replace("500000", monto))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$", hasKey("fechaValoracion")))
                .andExpect(jsonPath("$.fechaValoracion").value((Object) null));

        assertThat(guardadas()).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("400 con la lista de campos obligatorios que faltan")
    void camposObligatorios() throws Exception {
        simular("afiliado", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[*].campo").value(containsInAnyOrder(
                        "fechaRadicacion", "motivo", "fechaAfiliacion",
                        "saldoDisponible", "valorEmbargos", "montoSolicitado")));
    }

    @ParameterizedTest(name = "{0} por {1}")
    @CsvSource(delimiter = '|', value = {
        "7654321.50 | 1.001",
        "7654321.50 | 1E+2147483647",
        "500000 | 1.5",
        "\"VI\" | \"ED\"",
        "\"VI\" | \"DEMASIADO LARGO\"",
        "2026-03-10 | 9999-12-31"
    })
    @DisplayName("400 si un dato no cabe en los campos del legado, sin repetir el valor ni guardar")
    void datoInvalido(String original, String reemplazo) throws Exception {
        long antes = guardadas();

        String respuesta = simular("afiliado", SOLICITUD.replace(original, reemplazo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.length()").value(1))
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain(reemplazo.replace("\"", ""));
        assertThat(guardadas()).isEqualTo(antes);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "{", "[]",
        "{\"fechaRadicacion\": \"2026-02-30\"}",
        "{\"fechaRadicacion\": \"10/03/2026\"}",
        "{\"saldoDisponible\": \"mucho\"}",
        "{\"saldoDisponible\": \"100\"}",
        "{\"saldoDisponible\": NaN}",
        "{\"fechaRadicacion\": \"2026-10-26T02:00:00Z\"}",
        "{\"fechaRadicacion\": \"2026-3-10\"}",
        "{\"fechaRadicacion\": \"\"}",
        "{\"fechaAfiliacion\": [2026, 3, 10]}",
        "{\"fechaAfiliacion\": 20000}",
        "{\"motivo\": 5}"
    })
    @DisplayName("400 sin detalles internos si el JSON no se puede leer")
    void jsonIlegible(String cuerpo) throws Exception {
        String respuesta = simular("afiliado", cuerpo)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContainIgnoringCase("jackson", "java.", "exception", "mucho");
    }

    @Test
    @DisplayName("415 si el cuerpo no es JSON")
    void soloJson() throws Exception {
        mvc.perform(como("afiliado", MockMvcRequestBuilders.post(RUTA))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED).content("motivo=VI"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    @DisplayName("406 si el cliente no acepta JSON, sin guardar nada")
    void soloRespondeJson() throws Exception {
        long antes = guardadas();

        mvc.perform(como("afiliado", MockMvcRequestBuilders.post(RUTA)).accept(MediaType.TEXT_PLAIN)
                        .contentType(MediaType.APPLICATION_JSON).content(SOLICITUD))
                .andExpect(status().isNotAcceptable());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-es-un-uuid", "123", "00000000-0000-0000-0000-000000000000"})
    @DisplayName("RN-01: 404 con R99 si la simulación no existe")
    void inexistente(String id) throws Exception {
        consultar("asesor", id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @Test
    @DisplayName("SEG-01: 401 sin credenciales o con credenciales incorrectas, sin guardar nada")
    void sinCredenciales() throws Exception {
        long antes = guardadas();

        simular(null, SOLICITUD).andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"));
        simular("desconocido", SOLICITUD).andExpect(status().isUnauthorized());
        consultar(null, UUID.randomUUID().toString()).andExpect(status().isUnauthorized());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @Test
    @DisplayName("SEG-01: 403 si un auditor intenta simular, sin guardar nada")
    void auditorNoSimula() throws Exception {
        long antes = guardadas();

        simular("auditor", SOLICITUD).andExpect(status().isForbidden());
        // SEG-07: el permiso se comprueba antes que los datos.
        simular("auditor", "{").andExpect(status().isForbidden());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @ParameterizedTest(name = "roles {0}")
    @ValueSource(strings = {"OTRO", "AFILIADO,ASESOR"})
    @DisplayName("SEG-06: 403 si el usuario no tiene un único perfil conocido, sin guardar nada")
    void sinPerfilUnico(String roles) throws Exception {
        long antes = guardadas();
        var usuario = user("x").roles(roles.split(","));

        mvc.perform(MockMvcRequestBuilders.post(RUTA).with(usuario)
                .contentType(MediaType.APPLICATION_JSON).content(SOLICITUD)).andExpect(status().isForbidden());
        mvc.perform(MockMvcRequestBuilders.get(RUTA + "/no-es-un-uuid").with(usuario))
                .andExpect(status().isForbidden());

        assertThat(guardadas()).isEqualTo(antes);
    }

    @Test
    @DisplayName("SEG-03: un afiliado recibe por una simulación ajena lo mismo que por una inexistente")
    void simulacionAjena() throws Exception {
        String ajena = crear("afiliado");
        String inexistente = UUID.randomUUID().toString();

        String porAjena = consultar("afiliado2", ajena).andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String porInexistente = consultar("afiliado2", inexistente).andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        assertThat(porAjena.replace(ajena, "")).isEqualTo(porInexistente.replace(inexistente, ""));
    }

    @Test
    @DisplayName("SEG-04: un asesor ve los importes de una simulación ajena")
    void asesorVeAjenas() throws Exception {
        consultar("asesor", crear("afiliado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoDisponible").value(7654321.50));
    }

    @Test
    @DisplayName("SEG-04: un auditor recibe código, motivo y fechas, pero ningún importe")
    void auditorSinImportes() throws Exception {
        consultar("auditor", crear("afiliado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()").value(containsInAnyOrder(
                        "id", "codigoResultado", "descripcion", "motivo",
                        "fechaRadicacion", "fechaAfiliacion", "fechaValoracion")))
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.fechaValoracion").value("2026-03-10"));
    }

    @Test
    @DisplayName("SEG-02: el creador sale de la sesión, aunque el cuerpo indique otro")
    void creadorDeLaSesion() throws Exception {
        String cuerpo = SOLICITUD.replace("{\"fecha", "{\"creadaPor\": \"afiliado2\", \"perfil\": \"ASESOR\", \"fecha");
        String id = JsonPath.read(
                simular("afiliado", cuerpo).andReturn().getResponse().getContentAsString(), "$.id");

        consultar("afiliado2", id).andExpect(status().isNotFound());
        consultar("afiliado", id).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "GET, /api/v1/retiros-parciales/simulaciones",
        "DELETE, /api/v1/retiros-parciales/simulaciones/1",
        "PUT, /api/v1/retiros-parciales/simulaciones/1",
        "GET, /actuator/info",
        "GET, /actuator/env",
        "GET, /error",
        "GET, /cualquier-otra"
    })
    @DisplayName("SEG-01: lo que no está en la tabla de permisos se deniega")
    void denegadoPorDefecto(String metodo, String ruta) throws Exception {
        var verbo = org.springframework.http.HttpMethod.valueOf(metodo);

        mvc.perform(MockMvcRequestBuilders.request(verbo, ruta)).andExpect(status().isUnauthorized());
        mvc.perform(como("asesor", MockMvcRequestBuilders.request(verbo, ruta))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SEG-01: solo el estado de salud es público, sin detalles")
    void saludPublica() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\": \"UP\"}", true));
    }
}
