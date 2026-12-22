package co.com.proteccion.cis.retiros.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de extremo a extremo: controlador + Flyway + H2 reales, sin mocks. Confirma que el
 * comando y la consulta quedan correctamente separados (CQRS) y que un motivo de negocio
 * inválido (ver spec/spec.md, Regla 1) responde 201 con R01, no 400 — ver
 * infrastructure/web/SimularRetiroParcialRequest.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RetirosParcialesControllerIT {

    private static final String RUTA_BASE = "/api/v1/retiros-parciales/simulaciones";

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void simulaYLuegoConsultaLaMismaSimulacion() {
        Map<String, Object> solicitud = solicitudValidaDeVivienda();

        ResponseEntity<SimulacionResponse> respuestaCreacion =
                restTemplate.postForEntity(RUTA_BASE, solicitud, SimulacionResponse.class);

        assertThat(respuestaCreacion.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respuestaCreacion.getHeaders().getLocation()).isNotNull();
        SimulacionResponse creada = respuestaCreacion.getBody();
        assertThat(creada).isNotNull();
        assertThat(creada.codigoResultado()).isEqualTo("A00");
        assertThat(creada.montoAprobado()).isEqualTo(5_000_000L);

        ResponseEntity<SimulacionResponse> respuestaConsulta =
                restTemplate.getForEntity(RUTA_BASE + "/" + creada.id(), SimulacionResponse.class);

        assertThat(respuestaConsulta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuestaConsulta.getBody()).isEqualTo(creada);
    }

    @Test
    void consultarUnIdInexistenteDevuelve404() {
        ResponseEntity<String> respuesta =
                restTemplate.getForEntity(RUTA_BASE + "/" + UUID.randomUUID(), String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void unMotivoEstructuralmenteInvalidoDevuelve400() {
        Map<String, Object> solicitud = solicitudValidaDeVivienda();
        solicitud.put("motivo", "1");

        ResponseEntity<String> respuesta = restTemplate.postForEntity(RUTA_BASE, solicitud, String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unMotivoDeNegocioInvalidoDevuelve201ConR01NoUn400() {
        // "XX" tiene la forma correcta (dos letras) pero no es VI ni ED: debe ser una
        // respuesta de negocio (R01), no un error de validación HTTP.
        Map<String, Object> solicitud = solicitudValidaDeVivienda();
        solicitud.put("motivo", "XX");

        ResponseEntity<SimulacionResponse> respuesta =
                restTemplate.postForEntity(RUTA_BASE, solicitud, SimulacionResponse.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().codigoResultado()).isEqualTo("R01");
    }

    private Map<String, Object> solicitudValidaDeVivienda() {
        return new java.util.HashMap<>(Map.of(
                "fechaRadicacion", LocalDate.of(2024, 1, 10).toString(),
                "motivo", "VI",
                "fechaAfiliacion", LocalDate.of(2020, 1, 1).toString(),
                "saldoDisponible", new BigDecimal("10000000.00"),
                "valorEmbargos", BigDecimal.ZERO,
                "valorMatricula", 0L,
                "montoSolicitado", 5_000_000L
        ));
    }
}
