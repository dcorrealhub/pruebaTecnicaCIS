package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRegla;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.soporte.FuentesDelReto;
import co.com.proteccion.cis.retiros.soporte.SolicitudDePrueba;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class PersistenciaTest {

    @Autowired
    private RegistroSimulacionesJdbc registro;
    @Autowired
    private ConsultaSimulacionesJdbc consulta;

    private static Simulacion simulacion(SolicitudDePrueba solicitud) {
        var datos = solicitud.crear();
        var resultado = new SimuladorRetiro(PoliticasRetiro.aprobadas(), FuentesDelReto.calendario()).simular(datos);
        return new Simulacion(UUID.randomUUID(), datos, resultado, Instant.parse("2026-12-28T15:00:00.123456Z"));
    }

    @Test
    void recuperaUnaAprobacionTalComoSeGuardo() {
        Simulacion original = simulacion(SolicitudDePrueba.aprobable().motivo("ED").matricula("300000")
                .saldo("9999999999999.99").radicada("2026-04-30"));
        registro.guardar(original);
        assertThat(consulta.buscarPorId(original.id())).contains(original);
    }

    @Test
    void recuperaUnRechazoSinFecha() {
        Simulacion original = simulacion(SolicitudDePrueba.aprobable().embargos("5000000.55").monto("7"));
        registro.guardar(original);
        assertThat(consulta.buscarPorId(original.id())).contains(original);
    }

    @Test
    void devuelveVacioSiNoExiste() {
        assertThat(consulta.buscarPorId(UUID.randomUUID())).isEmpty();
    }

    @Test
    void unFalloAlGuardarLaExplicacionDeshaceTambienLaSimulacion() {
        Simulacion valida = simulacion(SolicitudDePrueba.aprobable().monto("0"));
        var reglaQueNoCabe = new ReglaAplicada("RN-01", ResultadoRegla.NO_CUMPLE, null, "x".repeat(301));
        var invalida = new Simulacion(valida.id(), valida.solicitud(),
                ResultadoSimulacion.rechazado(CodigoResultado.R04, List.of(reglaQueNoCabe)), valida.creadaEn());

        assertThatThrownBy(() -> registro.guardar(invalida)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(consulta.buscarPorId(invalida.id())).isEmpty();
    }
}
