package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static co.com.proteccion.cis.retiros.SolicitudDePrueba.educacion;
import static co.com.proteccion.cis.retiros.SolicitudDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import co.com.proteccion.cis.retiros.SolicitudDePrueba;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;

@JdbcTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import({RegistroSimulacionesJdbc.class, ConsultaSimulacionesJdbc.class})
class SimulacionesJdbcTest {

    @Autowired
    private RegistroSimulacionesJdbc registro;

    @Autowired
    private ConsultaSimulacionesJdbc consultas;

    static Stream<SolicitudDePrueba> solicitudes() {
        return Stream.of(
                vivienda().saldo("9999999999999.99").monto("9999999999999"),
                vivienda().saldo("1.11"),
                educacion("-1").embargos("0.01"),
                vivienda().radicada("0001-01-01").afiliada("0001-01-01"),
                vivienda().monto("-50000"),
                vivienda().embargos("1000000"),
                vivienda().afiliada("2026-01-01"),
                vivienda().motivo("O'; DROP--"),
                vivienda().motivo(""));
    }

    @ParameterizedTest
    @MethodSource("solicitudes")
    @DisplayName("Lo guardado se lee igual, tanto aprobaciones como rechazos")
    void guardaYLee(SolicitudDePrueba datos) {
        SolicitudRetiro solicitud = datos.crear();
        Simulacion simulacion = new Simulacion(
                UUID.randomUUID(), "ana", solicitud,
                SimuladorRetiro.conReglasDelLegado(fecha -> false).simular(solicitud));

        registro.guardar(simulacion);

        assertThat(consultas.buscar(simulacion.id())).contains(simulacion);
    }

    @Test
    @DisplayName("Un id inexistente no devuelve nada")
    void inexistente() {
        assertThat(consultas.buscar(UUID.randomUUID())).isEmpty();
    }
}
