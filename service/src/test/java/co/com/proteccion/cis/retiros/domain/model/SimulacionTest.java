package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SimulacionTest {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private final SolicitudRetiro solicitud = new SolicitudRetiro(
            LocalDate.of(2026, 3, 10), "ED", LocalDate.of(2019, 5, 20),
            new BigDecimal("1111111.11"), new BigDecimal("222222.22"),
            new BigDecimal("333333"), new BigDecimal("444444"));

    @Test
    @DisplayName("C-12: el texto de una solicitud no muestra ninguno de sus datos")
    void textoDeLaSolicitud() {
        assertThat(solicitud).hasToString("SolicitudRetiro[datos omitidos]");
    }

    @Test
    @DisplayName("C-12: el texto de una simulación solo muestra el id y el código")
    void textoDeLaSimulacion() {
        var resultado = new ResultadoSimulacion(CodigoResultado.A01, new BigDecimal("333333"), LocalDate.of(2026, 3, 10));

        assertThat(new Simulacion(ID, solicitud, resultado)).hasToString("Simulacion[id=" + ID + ", codigo=A01]");
    }

    @Test
    @DisplayName("C-12: el texto de un resultado y de una consulta no muestra el monto ni la fecha")
    void textoDelResultadoYDeLaConsulta() {
        var monto = new BigDecimal("333333");
        var fecha = LocalDate.of(2026, 3, 10);

        assertThat(new ResultadoSimulacion(CodigoResultado.A01, monto, fecha))
                .hasToString("ResultadoSimulacion[codigo=A01]");
        assertThat(new SimulacionConsultada(ID, CodigoResultado.A01, monto, fecha))
                .hasToString("SimulacionConsultada[id=" + ID + ", codigo=A01]");
    }
}
