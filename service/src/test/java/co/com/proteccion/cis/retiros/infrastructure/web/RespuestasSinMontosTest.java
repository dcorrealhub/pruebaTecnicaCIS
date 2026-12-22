package co.com.proteccion.cis.retiros.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class RespuestasSinMontosTest {

    private static final BigDecimal MONTO = new BigDecimal("123456");
    private static final LocalDate FECHA = LocalDate.of(2025, 6, 10);
    private static final UUID ID = UUID.randomUUID();

    @Test
    void laRespuestaDelComandoNoEscribeElMontoEnTexto() {
        var respuesta = new SimulacionCreadaResponse(ID, "A00", MONTO, FECHA);

        assertThat(respuesta.toString()).contains(ID.toString(), "A00").doesNotContain("123456");
    }

    @Test
    void laRespuestaDeLaConsultaNoEscribeElMontoEnTexto() {
        var respuesta = new SimulacionConsultadaResponse(ID, FECHA, "VI", "A00", MONTO, FECHA);

        assertThat(respuesta.toString()).contains(ID.toString(), "A00").doesNotContain("123456");
    }
}
