package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionVista;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SimulacionJdbcRepositoryTest {

    @Autowired
    private SimulacionJdbcRepository repositorio;

    private void idaYVuelta(ResultadoSimulacion resultado) {
        Simulacion simulacion = new Simulacion(UUID.randomUUID(), LocalDate.parse("2026-03-10"), "VI",
                new BigDecimal("500"), resultado, Instant.parse("2026-03-10T12:00:00.123456Z"));

        repositorio.guardar(simulacion);

        // isEqualTo del record: compara los ocho campos contra lo guardado.
        assertThat(repositorio.buscar(simulacion.id())).contains(new SimulacionVista(simulacion.id(),
                simulacion.fechaRadicacion(), simulacion.motivo(), simulacion.montoSolicitado(), resultado.codigo(),
                resultado.montoAprobado(), resultado.fechaValoracion(), simulacion.creadaEn()));
    }

    @Test
    void recuperaUnaAprobada() {
        idaYVuelta(new ResultadoSimulacion(CodigoResultado.A01, new BigDecimal("450"), LocalDate.parse("2026-03-10")));
    }

    @Test
    void recuperaUnaRechazadaSinFecha() {
        idaYVuelta(new ResultadoSimulacion(CodigoResultado.R02, BigDecimal.ZERO, null));
    }

    @Test
    void inexistenteDevuelveVacio() {
        assertThat(repositorio.buscar(UUID.randomUUID())).isEmpty();
    }
}
