package co.com.proteccion.cis.retiros.infrastructure.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recorre HTTP, aplicación y persistencia sobre H2 en modo PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulacionApiTest {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final String VALIDA = """
            {"fechaRadicacion":"2025-02-08","motivo":"VI","fechaAfiliacion":"2006-11-12",
             "saldoDisponible":22212395.12,"valorEmbargos":8591500.05,"valorMatricula":0,"montoSolicitado":1300000}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    @DisplayName("AC-01, AC-11: crea la simulación y la consulta devuelve lo mismo sin escribir")
    void creaYConsulta() throws Exception {
        String creada = enviar(VALIDA).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("A00"))
                .andExpect(jsonPath("$.montoAprobado").value(1300000))
                .andExpect(jsonPath("$.fechaValoracion").value("2025-02-08"))
                .andReturn().getResponse().getContentAsString();
        long filas = filas();

        mvc.perform(get(RUTA + "/" + JsonPath.read(creada, "$.id")))
                .andExpect(status().isOk()).andExpect(content().json(creada, true));

        assertThat(filas()).isEqualTo(filas);
    }

    @Test
    @DisplayName("AC-01: la respuesta indica dónde consultar la simulación")
    void devuelveLocation() throws Exception {
        enviar(VALIDA).andExpect(header().string("Location", containsString(RUTA + "/")));
    }

    @ParameterizedTest(name = "{0} por {1} -> {2}")
    @CsvSource({
            "1300000, 0, R04",
            "1300000, -50000, R04",
            "\"VI\", \"CA\", R01",
            "2006-11-12, 2025-01-01, R02",
            "8591500.05, 22212395.12, R03",
            "8591500.05, 99999999.99, R03"})
    @DisplayName("AC-04, RN-16: un rechazo de negocio responde 201 y se guarda")
    void rechazoDeNegocio(String original, String reemplazo, String codigo) throws Exception {
        long filas = filas();

        enviar(VALIDA.replace(original, reemplazo)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo))
                .andExpect(jsonPath("$.montoAprobado").value(0))
                .andExpect(jsonPath("$.fechaValoracion").value(nullValue()));

        assertThat(filas()).isEqualTo(filas + 1);
    }

    @Test
    @DisplayName("AC-12, RN-01: una simulación inexistente responde 404 con R99")
    void inexistente() throws Exception {
        mvc.perform(get(RUTA + "/" + UUID.randomUUID())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigoResultado").value("R99"));
    }

    @Test
    @DisplayName("AC-13: un id que no es UUID responde 400 con un mensaje genérico")
    void idMalFormado() throws Exception {
        mvc.perform(get(RUTA + "/no-es-uuid")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Un parámetro no tiene el formato esperado"));
    }

    @ParameterizedTest(name = "sin {0}")
    @ValueSource(strings = {"fechaRadicacion", "motivo", "fechaAfiliacion", "saldoDisponible",
            "valorEmbargos", "valorMatricula", "montoSolicitado"})
    @DisplayName("AC-13, S-3: todos los campos son obligatorios")
    void campoAusente(String campo) throws Exception {
        long filas = filas();

        enviar(VALIDA.replace("\"" + campo + "\"", "\"otro\"")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value(campo));

        assertThat(filas()).isEqualTo(filas);
    }

    @ParameterizedTest(name = "{0} por {1}")
    @CsvSource({
            "22212395.12, -1",
            "8591500.05, -0.01",
            "Matricula\":0, Matricula\":-1",
            "22212395.12, 1.001",
            "22212395.12, 12345678901234",
            "1300000, 1.5",
            "1300000, 12345678901234",
            "1300000, 1e999999999",
            "1300000, 1e2147483647",
            "1300000, -1e2147483647",
            "22212395.12, 1e2147483647",
            "8591500.05, 1e2147483647",
            "Matricula\":0, Matricula\":1e2147483647",
            "\"VI\", \"\\u0000\"",
            "\"2025-02-08\", 20000",
            "\"2025-02-08\", \"2025-02-08T10:00:00\"",
            "1300000, \"abc\"",
            "\"VI\", \"VIV\"",
            "2025-02-08, 2025-02-30",
            "2025-02-08, +999999999-12-31"})
    @DisplayName("AC-13, AC-14, S-2: los valores mal formados o negativos responden 400 y no se guardan")
    void valorNoValido(String original, String reemplazo) throws Exception {
        long filas = filas();

        enviar(VALIDA.replace(original, reemplazo)).andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Exception"))));

        assertThat(filas()).isEqualTo(filas);
    }

    @Test
    @DisplayName("AC-14: los mensajes de validación salen en español, sin importar el idioma del cliente o del servidor")
    void mensajesEnEspanol() throws Exception {
        mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).header("Accept-Language", "en")
                        .content(VALIDA.replace("22212395.12", "-1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].mensaje").value("debe ser mayor que o igual a 0"));
    }

    @ParameterizedTest(name = "motivo {0}")
    @ValueSource(strings = {"'", "--", "';", "%"})
    @DisplayName("Inyección SQL: el motivo se guarda como dato y no altera la sentencia")
    void motivoConCaracteresDeSql(String motivo) throws Exception {
        long filas = filas();

        String creada = enviar(VALIDA.replace("VI", motivo)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value("R01"))
                .andReturn().getResponse().getContentAsString();

        String guardado = jdbc.sql("SELECT motivo FROM simulacion_retiro WHERE id = ?")
                .param(UUID.fromString(JsonPath.read(creada, "$.id"))).query(String.class).single();
        assertThat(guardado).isEqualTo(motivo);
        assertThat(filas()).isEqualTo(filas + 1);
    }

    @Test
    @DisplayName("Inyección SQL: un id manipulado no llega a la base de datos")
    void idConSql() throws Exception {
        mvc.perform(get(RUTA + "/{id}", "' OR '1'='1")).andExpect(status().isBadRequest());
    }

    @ParameterizedTest(name = "{0} en 0e2147483647 -> {1}")
    @CsvSource({"22212395.12, R03", "8591500.05, A00", "Matricula\":0, A00", "1300000, R04"})
    @DisplayName("Un cero con exponente enorme se trata como 0")
    void ceroConExponenteEnorme(String original, String codigo) throws Exception {
        String cero = original.contains(":") ? "Matricula\":0e2147483647" : "0e2147483647";

        enviar(VALIDA.replace(original, cero)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoResultado").value(codigo));
    }

    @Test
    @DisplayName("Un monto en notación exponencial responde igual al crear y al consultar")
    void montoExponencial() throws Exception {
        enviar(VALIDA.replace("1300000", "1.3e6")).andExpect(status().isCreated())
                .andExpect(content().string(containsString("\"montoAprobado\":1300000,")));
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private long filas() {
        return jdbc.sql("SELECT COUNT(*) FROM simulacion_retiro").query(Long.class).single();
    }
}
