package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.RetiroParcialSimulador;
import co.com.proteccion.cis.retiros.domain.model.SimulacionGuardada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiroParcial;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepositorioPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SimularRetiroParcialCommandHandlerTest {

    @Test
    void ejecutarCalculaElResultadoYLoPersisteConUnIdGenerado() {
        RepositorioEnMemoria repositorio = new RepositorioEnMemoria();
        RetiroParcialSimulador simulador = new RetiroParcialSimulador(fecha -> false);
        SimularRetiroParcialCommandHandler handler = new SimularRetiroParcialCommandHandler(simulador, repositorio);

        SimularRetiroParcialCommand comando = new SimularRetiroParcialCommand(
                LocalDate.of(2024, 1, 10),
                "VI",
                LocalDate.of(2020, 1, 1),
                new BigDecimal("10000000.00"),
                BigDecimal.ZERO,
                0L,
                5_000_000L
        );

        SimulacionCreada creada = handler.ejecutar(comando);

        assertThat(creada.id()).isNotNull();
        assertThat(creada.resultado().codigoResultado()).isEqualTo(CodigoResultado.A00);
        assertThat(creada.resultado().montoAprobado()).isEqualTo(5_000_000L);
        assertThat(repositorio.buscarPorId(creada.id())).isPresent();
    }

    private static final class RepositorioEnMemoria implements SimulacionRepositorioPort {

        private final Map<UUID, SimulacionGuardada> almacen = new HashMap<>();

        @Override
        public void guardar(UUID id, SolicitudRetiroParcial solicitud, ResultadoSimulacion resultado) {
            almacen.put(id, new SimulacionGuardada(id, solicitud, resultado));
        }

        @Override
        public Optional<SimulacionGuardada> buscarPorId(UUID id) {
            return Optional.ofNullable(almacen.get(id));
        }
    }
}
