package co.com.proteccion.cis.retiros.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import co.com.proteccion.cis.retiros.application.query.SimulacionNoExisteException;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.soporte.FuentesDelReto;
import co.com.proteccion.cis.retiros.soporte.SolicitudDePrueba;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Casos de uso sin Spring ni base de datos. */
class CasosDeUsoTest {

    private static final Instant AHORA = Instant.parse("2026-12-28T15:00:00.123456789Z");

    private final List<Simulacion> guardadas = new ArrayList<>();
    private final SimularRetiroHandler simular = new SimularRetiroHandler(
            new SimuladorRetiro(PoliticasRetiro.aprobadas(), FuentesDelReto.calendario()), guardadas::add,
            Clock.fixed(AHORA, ZoneOffset.UTC));

    private Simulacion ejecutar(SolicitudDePrueba solicitud) {
        return simular.ejecutar(new SimularRetiroCommand(solicitud.crear()));
    }

    @Test
    void guardaLoMismoQueDevuelve() {
        Simulacion simulacion = ejecutar(SolicitudDePrueba.aprobable());
        assertThat(guardadas).containsExactly(simulacion);
        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.A00);
        assertThat(simulacion.creadaEn()).as("microsegundos, la precisión de la base de datos")
                .isEqualTo("2026-12-28T15:00:00.123456Z");
    }

    @Test
    void guardaTambienLosRechazosConIdPropio() {
        Simulacion una = ejecutar(SolicitudDePrueba.aprobable().monto("0"));
        Simulacion otra = ejecutar(SolicitudDePrueba.aprobable().monto("0"));
        assertThat(guardadas).containsExactly(una, otra);
        assertThat(una.id()).isNotEqualTo(otra.id());
    }

    @Test
    @Tag("RN-11")
    void noGuardaNadaSiFaltaElCalendario() {
        assertThatThrownBy(() -> ejecutar(SolicitudDePrueba.aprobable().radicada("2027-12-31")))
                .isInstanceOf(CalendarioNoDisponibleException.class);
        assertThat(guardadas).isEmpty();
    }

    @Test
    void consultaLaSimulacionGuardada() {
        Simulacion simulacion = ejecutar(SolicitudDePrueba.aprobable());
        var consultar = new ConsultarSimulacionHandler(id -> Optional.of(simulacion).filter(s -> s.id().equals(id)));
        assertThat(consultar.ejecutar(new ConsultarSimulacionQuery(simulacion.id()))).isEqualTo(simulacion);
        assertThatThrownBy(() -> consultar.ejecutar(new ConsultarSimulacionQuery(UUID.randomUUID())))
                .isInstanceOf(SimulacionNoExisteException.class);
    }
}
