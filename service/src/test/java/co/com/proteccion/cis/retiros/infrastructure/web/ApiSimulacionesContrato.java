package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Contrato REST (spec 10), común a H2 y PostgreSQL. Cada prueba deshace sus cambios. */
@Transactional
@ExtendWith(OutputCaptureExtension.class)
abstract class ApiSimulacionesContrato {

    private static final String RUTA = "/api/v1/retiros-parciales/simulaciones";
    private static final String INEXISTENTE = "00000000-0000-4000-8000-000000000000";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private RepositorioSimulaciones repositorio;
    @Autowired
    private JdbcClient jdbc;

    @Test
    @DisplayName("RN-15: crear y consultar una simulación aprobada parcialmente")
    void crearYConsultar() throws Exception {
        var creada = simular(peticionBase())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn().getResponse();

        String ubicacion = creada.getHeader("Location");
        assertThat(ubicacion).matches(RUTA + "/[0-9a-f-]{36}");
        assertThat(creada.getContentAsString()).isEqualTo("""
                {"id":"%s","codigoResultado":"A01","montoAprobado":13500000,"fechaValoracion":"2026-03-10"}"""
                .formatted(ubicacion.substring(RUTA.length() + 1)));
        mvc.perform(get(ubicacion))
                .andExpect(status().isOk())
                .andExpect(content().string(creada.getContentAsString()));
    }

    @Test
    @DisplayName("RN-10: educación con matrícula se aprueba por lo solicitado")
    void educacion() throws Exception {
        var peticion = peticionBase();
        peticion.put("motivo", "\"ED\"");
        peticion.put("valorMatricula", "4000000");
        peticion.put("montoSolicitado", "3500000");

        verificarCreada(peticion, "A00", 3500000, "2026-03-10");
    }

    @ParameterizedTest(name = "{0} = {1}: {2}")
    @DisplayName("RN-03, RN-04, RN-06, RN-08, RN-15: un rechazo de negocio responde 201 y se guarda")
    @CsvSource(delimiter = '|', value = {
            "motivo          | \"XX\"         | R01",
            "motivo          | \"CA\"         | R01",
            "motivo          | \"vi\"         | R01",
            "motivo          | \"\"           | R01",
            "motivo          | \"\\t\\n\"     | R01",
            "fechaAfiliacion | \"2025-12-10\" | R02",
            "valorEmbargos   | 20000000.00    | R03",
            "montoSolicitado | 0              | R04",
            "montoSolicitado | -50000         | R04"
    })
    void rechazos(String campo, String valor, String codigo) throws Exception {
        verificarCreada(con(campo, valor), codigo, 0, null);
    }

    @ParameterizedTest(name = "{0} = {1}")
    @DisplayName("C-11: 1000.0 y 1E3 se aceptan y se responden como 1000")
    @ValueSource(strings = {"1000.0", "1E3"})
    void enteroConDecimalCero(String monto) throws Exception {
        verificarCreada(con("montoSolicitado", monto), "A00", 1000, "2026-03-10");
    }

    @Test
    @DisplayName("RN-09, C-17: la matrícula no afecta a VI y los campos desconocidos, como id, se ignoran")
    void camposQueNoAfectan() throws Exception {
        var peticion = con("valorMatricula", "1");
        peticion.put("id", "\"" + INEXISTENTE + "\"");
        peticion.put("otro", "{\"a\": [1]}");

        verificarCreada(peticion, "A01", 13500000, "2026-03-10");
        mvc.perform(get(RUTA + "/" + INEXISTENTE)).andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "{0}: {1}")
    @DisplayName("10.1, 10.2: un campo mal formado responde 400, lo nombra y no se guarda nada")
    @CsvSource(delimiter = '|', value = {
            "motivo          | ausente",
            "motivo          | null",
            "motivo          | \"VIV\"",
            "motivo          | 5",
            "motivo          | \"\\u0000\"",
            "motivo          | \"V\\u0000\"",
            "motivo          | \"\\ud83d\"",
            "motivo          | \"\\ude00\"",
            "fechaRadicacion | ausente",
            "fechaRadicacion | null",
            "fechaRadicacion | \"2026-02-30\"",
            "fechaRadicacion | \"0000-01-01\"",
            "fechaRadicacion | \"10/03/2026\"",
            "fechaRadicacion | \"+12026-03-10\"",
            "fechaRadicacion | 20260310",
            "fechaAfiliacion | ausente",
            "fechaAfiliacion | \"0000-01-01\"",
            "fechaAfiliacion | \"2019-5-20\"",
            "saldoDisponible | ausente",
            "saldoDisponible | null",
            "saldoDisponible | \"1000\"",
            "saldoDisponible | true",
            "saldoDisponible | 10000000000000.00",
            "saldoDisponible | 0.001",
            "valorEmbargos   | ausente",
            "valorEmbargos   | 0.001",
            "valorEmbargos   | -10000000000000",
            "valorMatricula  | \"1\"",
            "valorMatricula  | 0.5",
            "valorMatricula  | 10000000000000",
            "montoSolicitado | ausente",
            "montoSolicitado | \"abc\"",
            "montoSolicitado | 1000.50",
            "montoSolicitado | 10000000000000"
    })
    void campoMalFormado(String campo, String valor) throws Exception {
        var peticion = con(campo, valor);
        if (valor.equals("ausente")) {
            peticion.remove(campo);
        }

        verificarPeticionInvalida(json(peticion), campo);
    }

    @ParameterizedTest(name = "{0} = {1}")
    @DisplayName("Un número con exponente enorme responde 400 sin expandirse")
    @CsvSource({
            "saldoDisponible, 1E+999999999",
            "valorEmbargos, -1E+999999999",
            "valorMatricula, 1E+999999999",
            "montoSolicitado, 1E+999999999",
            "montoSolicitado, 1E-999999999",
            // Quitar sus ceros finales desborda la escala de BigDecimal.
            "saldoDisponible, 100E2147483647",
            "valorEmbargos, 100E2147483647",
            "valorMatricula, 100E2147483647",
            "montoSolicitado, 100E2147483647"
    })
    @Timeout(5)
    void exponenteEnorme(String campo, String numero) throws Exception {
        verificarPeticionInvalida(json(con(campo, numero)), campo);
    }

    @Test
    @DisplayName("10.5: varios errores se informan juntos, con el cuerpo exacto de la spec")
    void variosErrores() throws Exception {
        var peticion = con("motivo", "\"ED\"");
        peticion.put("fechaRadicacion", "\"2026-02-30\"");

        simular(peticion)
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "title": "Petición mal formada",
                          "status": 400,
                          "detail": "La petición tiene campos ausentes o inválidos.",
                          "errores": [
                            {"campo": "fechaRadicacion", "mensaje": "Debe ser una fecha válida con formato AAAA-MM-DD."},
                            {"campo": "valorMatricula", "mensaje": "Es obligatorio cuando el motivo es ED."}
                          ]
                        }""", true));
    }

    @Test
    @DisplayName("RN-05, C-3: un neto que no cabe responde 400 con los dos campos")
    void netoQueNoCabe() throws Exception {
        var peticion = con("saldoDisponible", "9999999999999.99");
        peticion.put("valorEmbargos", "-0.01");

        verificarPeticionInvalida(json(peticion), "saldoDisponible", "valorEmbargos");
    }

    @Test
    @DisplayName("RN-14, C-8: una valoración que no cabe responde 400, pero R04 tiene prioridad")
    void fechaQueNoCabe() throws Exception {
        var peticion = con("fechaRadicacion", "\"9999-12-31\"");
        verificarPeticionInvalida(json(peticion), "fechaRadicacion");

        peticion.put("montoSolicitado", "0");
        verificarCreada(peticion, "R04", 0, null);
    }

    @ParameterizedTest(name = "[{0}]")
    @DisplayName("10.4, C-17: un cuerpo que no es un objeto JSON válido responde 400 con errores vacía")
    @ValueSource(strings = {
            "", "{", "hola", "null", "[]", "\"texto\"", "5",
            "{\"montoSolicitado\": 1, \"montoSolicitado\": 2}",
            "{} {}", "{} sobra",
            "{\"montoSolicitado\": 1E+99999999999}"
    })
    @Timeout(5)
    void jsonIlegible(String cuerpo) throws Exception {
        verificarPeticionInvalida(cuerpo);
    }

    @Test
    @DisplayName("C-17: un campo repetido o texto sobrante invalida una petición por lo demás correcta")
    void irregularConDatosValidos() throws Exception {
        String valida = json(peticionBase());

        verificarPeticionInvalida(valida + " sobra");
        verificarPeticionInvalida(valida.replaceFirst("\\{", "{\"montoSolicitado\": 1, "));
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Los 400 no escriben en los logs valores de la solicitud ni el JSON")
    @ValueSource(strings = {
            "{\"saldoDisponible\": \"DATO87654321\", \"motivo\": \"DATO87654321\", \"fechaRadicacion\": \"DATO87654321\"}",
            "{\"saldoDisponible\": 87654321876543218765.4321}",
            "{\"saldoDisponible\": DATO87654321}",
            "{\"DATO87654321\": 1, \"DATO87654321\": 2}",
            "{\"saldoDisponible\": 87654321",
            "DATO87654321"
    })
    void logsDeLos400(String cuerpo, CapturedOutput salida) throws Exception {
        int antes = salida.getAll().length();

        String respuesta = enviar(cuerpo).andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain("87654321");
        assertThat(salida.getAll().substring(antes)).doesNotContain("87654321", "saldoDisponible");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("RN-01, C-5: un id inexistente o que no es UUID responde 404 con R99")
    @ValueSource(strings = {INEXISTENTE, "no-es-un-uuid", "1-1-1-1-1", "123"})
    void consultaInexistente(String id) throws Exception {
        mvc.perform(get(RUTA + "/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("""
                        {
                          "title": "Simulación no encontrada",
                          "status": 404,
                          "detail": "No existe una simulación con el id indicado.",
                          "codigoResultado": "R99"
                        }""", true));
    }

    @Test
    @DisplayName("RN-01, C-5: un id existente sin el cero inicial de un grupo no es un UUID y responde 404 con R99")
    void idSinCeroInicial() throws Exception {
        var solicitud = new SolicitudRetiro(LocalDate.of(2026, 3, 10), "XX", LocalDate.of(2019, 5, 20),
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE);
        repositorio.guardar(new Simulacion(UUID.fromString("0a7e9b15-02a8-4d0f-8e21-0b93d5a7f6c2"),
                solicitud, ResultadoSimulacion.rechazado(CodigoResultado.R01)));

        for (String completo : List.of(
                "0a7e9b15-02a8-4d0f-8e21-0b93d5a7f6c2", "0A7E9B15-02A8-4D0F-8E21-0B93D5A7F6C2")) {
            mvc.perform(get(RUTA + "/" + completo)).andExpect(status().isOk());
        }
        for (String incompleto : List.of(
                "a7e9b15-02a8-4d0f-8e21-0b93d5a7f6c2",
                "0a7e9b15-2a8-4d0f-8e21-0b93d5a7f6c2",
                "0a7e9b15-02a8-4d0f-8e21-b93d5a7f6c2")) {
            mvc.perform(get(RUTA + "/" + incompleto))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigoResultado").value("R99"));
        }
    }

    @Test
    @DisplayName("C-16: los errores HTTP que Spring clasifica conservan su código, sin R99")
    void otrosErroresHttp() throws Exception {
        long antes = guardadas();

        verificarErrorHttp(mvc.perform(put(RUTA)), 405).andExpect(header().string("Allow", "POST"));
        verificarErrorHttp(mvc.perform(post(RUTA).contentType(MediaType.TEXT_PLAIN).content("hola")), 415);
        verificarErrorHttp(mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_PLAIN).content(json(peticionBase()))), 406);
        verificarErrorHttp(mvc.perform(get("/api/v1/otra-ruta")), 404);

        assertThat(guardadas()).as("Un 406 no debe guardar la simulación").isEqualTo(antes);
    }

    private void verificarCreada(Map<String, String> peticion, String codigo, int monto, String fecha) throws Exception {
        long antes = guardadas();
        var creada = simular(peticion).andExpect(status().isCreated()).andReturn().getResponse();

        String id = creada.getHeader("Location").substring(RUTA.length() + 1);
        String cuerpo = "{\"id\":\"%s\",\"codigoResultado\":\"%s\",\"montoAprobado\":%d,\"fechaValoracion\":%s}"
                .formatted(id, codigo, monto, fecha == null ? "null" : '"' + fecha + '"');
        assertThat(creada.getContentAsString()).isEqualTo(cuerpo);
        mvc.perform(get(creada.getHeader("Location")))
                .andExpect(status().isOk())
                .andExpect(content().string(cuerpo));
        assertThat(guardadas()).isEqualTo(antes + 1);
    }

    private void verificarPeticionInvalida(String cuerpo, String... campos) throws Exception {
        long antes = guardadas();

        enviar(cuerpo)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Petición mal formada"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errores.length()").value(campos.length))
                .andExpect(jsonPath("$.errores[*].campo", containsInAnyOrder((Object[]) campos)))
                .andExpect(jsonPath("$.codigoResultado").doesNotExist());
        assertThat(guardadas()).isEqualTo(antes);
    }

    private static ResultActions verificarErrorHttp(ResultActions respuesta, int estado) throws Exception {
        return respuesta
                .andExpect(status().is(estado))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(estado))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.codigoResultado").doesNotExist());
    }

    private ResultActions simular(Map<String, String> peticion) throws Exception {
        return enviar(json(peticion));
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private long guardadas() {
        return jdbc.sql("SELECT count(*) FROM simulacion_retiro").query(Long.class).single();
    }

    private static Map<String, String> con(String campo, String valor) {
        var peticion = peticionBase();
        peticion.put(campo, valor);
        return peticion;
    }

    /** La petición base de 10.5. Los valores son JSON literal, para poder enviar valores inválidos. */
    private static Map<String, String> peticionBase() {
        var peticion = new LinkedHashMap<String, String>();
        peticion.put("fechaRadicacion", "\"2026-03-10\"");
        peticion.put("motivo", "\"VI\"");
        peticion.put("fechaAfiliacion", "\"2019-05-20\"");
        peticion.put("saldoDisponible", "20000000.00");
        peticion.put("valorEmbargos", "5000000.00");
        peticion.put("montoSolicitado", "15000000");
        return peticion;
    }

    private static String json(Map<String, String> peticion) {
        return peticion.entrySet().stream()
                .map(campo -> "\"" + campo.getKey() + "\": " + campo.getValue())
                .collect(Collectors.joining(", ", "{", "}"));
    }
}
