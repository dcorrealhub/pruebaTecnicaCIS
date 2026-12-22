package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionRegistrada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

@SpringBootTest
@ActiveProfiles("test")
class RepositorioSimulacionesJdbcTest {

    @Autowired
    private SimularRetiroHandler handler;

    @Autowired
    private RepositorioSimulacionesJdbc repositorio;

    @Test
    void recuperaUnaAprobacionConSuFecha() {
        Simulacion guardada = handler.ejecutar(solicitud("VI", "900"));

        SimulacionRegistrada leida = repositorio.buscarPorId(guardada.id()).orElseThrow();

        assertThat(leida.resultado().codigo()).isEqualTo(guardada.resultado().codigo());
        assertThat(leida.resultado().montoAprobado()).isEqualByComparingTo("900");
        assertThat(leida.resultado().fechaValoracion()).contains(LocalDate.parse("2025-06-10"));
    }

    @Test
    void recuperaUnRechazoSinFecha() {
        Simulacion guardada = handler.ejecutar(solicitud("CA", "900"));

        SimulacionRegistrada leida = repositorio.buscarPorId(guardada.id()).orElseThrow();

        assertThat(leida.resultado().fechaValoracion()).isEmpty();
    }

    @Test
    void unIdentificadorInexistenteNoDevuelveNada() {
        assertThat(repositorio.buscarPorId(UUID.randomUUID())).isEmpty();
    }

    private static SolicitudRetiro solicitud(String motivo, String solicitado) {
        return new SolicitudRetiro(LocalDate.parse("2025-06-10"), motivo, LocalDate.parse("2020-01-15"),
                new BigDecimal("1000.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal(solicitado));
    }
}
