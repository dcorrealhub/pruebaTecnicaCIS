package co.com.proteccion.cis.retiros;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("paridad")
@AutoConfigureMockMvc
@Transactional
class SimulacionesWebTest {
    private static final String API = "/api/v1/retiros-parciales/simulaciones";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void consultarYReemplazarResultado() throws Exception {
        jdbc.update("""
                INSERT INTO solicitudes (id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                    saldo_disponible, valor_embargos, valor_matricula, monto_solicitado)
                VALUES ('S1','2026-05-10','VI','2025-05-31',100,0,0,90)
                """);
        mvc.perform(get(API + "/S1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("SIN_SIMULACION"));
        String entrada = "{\"idSolicitud\":\"S1\"}";
        mvc.perform(post(API).contentType("application/json").content(entrada))
                .andExpect(status().isOk()).andExpect(content().json("""
                        {"idSolicitud":"S1","codigo":"A00","montoAprobado":90,"fechaValoracion":"2026-05-10"}
                        """, true));
        jdbc.update("UPDATE solicitudes SET monto_solicitado = 0 WHERE id_solicitud = 'S1'");
        for (int i = 0; i < 2; i++) {
            mvc.perform(get(API + "/S1")).andExpect(status().isOk()).andExpect(jsonPath("$.codigo").value("A00"));
        }
        mvc.perform(post(API).contentType("application/json").content(entrada))
                .andExpect(status().isOk()).andExpect(jsonPath("$.codigo").value("R04"));
        mvc.perform(get(API + "/S1")).andExpect(status().isOk()).andExpect(content().json("""
                {"idSolicitud":"S1","codigo":"R04","montoAprobado":0,"fechaValoracion":null}
                """, true));
        assertThat(jdbc.queryForObject("SELECT fecha_valoracion FROM solicitudes WHERE id_solicitud='S1'",
                LocalDate.class)).isEqualTo(LocalDate.of(1, 1, 1));
    }

    @Test
    void claveAusente() throws Exception {
        mvc.perform(post(API).contentType("application/json").content("{\"idSolicitud\":\"FALTA\"}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":\"R99\"}", true));
        mvc.perform(get(API + "/FALTA")).andExpect(status().isNotFound())
                .andExpect(content().json("{\"codigo\":\"R99\"}", true));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM solicitudes WHERE id_solicitud='FALTA'",
                Integer.class)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "{", "{\"idSolicitud\":1}", "{\"idSolicitud\":\" \"}",
            "{\"idSolicitud\":\"A\\u0000B\"}", "{\"idSolicitud\":\"A\\tB\"}",
            "{\"idSolicitud\":\"12345678901\"}", "{\"idSolicitud\":\"S1\",\"monto\":1}"})
    void estructuraInvalida(String cuerpo) throws Exception {
        mvc.perform(post(API).contentType("application/json").content(cuerpo)).andExpect(status().isBadRequest());
    }

    @Test
    void errorTecnicoConservaResultadoAnterior() throws Exception {
        jdbc.update("""
                INSERT INTO solicitudes (id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                    saldo_disponible, valor_embargos, valor_matricula, monto_solicitado,
                    codigo, monto_aprobado, fecha_valoracion)
                VALUES ('LIM','2026-05-10','VI','2025-05-31',9999999999999.99,-1,0,90,
                        'A01',80,'2026-05-10')
                """);
        mvc.perform(post(API).contentType("application/json").content("{\"idSolicitud\":\"LIM\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("{\"error\":\"ERROR_TECNICO\"}", true));
        assertThat(jdbc.queryForObject("SELECT codigo FROM solicitudes WHERE id_solicitud='LIM'",
                String.class)).isEqualTo("A01");
    }

    @Test
    void validarRutaYTipoDeContenido() throws Exception {
        mvc.perform(get(API + "/12345678901")).andExpect(status().isBadRequest());
        mvc.perform(get(API + "/A" + (char) 127 + "B")).andExpect(status().isBadRequest());
        mvc.perform(post(API).contentType("text/plain").content("S1")).andExpect(status().isUnsupportedMediaType());
    }
}
