package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionGuardada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiroParcial;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepositorioPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObtenerSimulacionQueryHandlerTest {

    @Test
    void ejecutarDevuelveLaSimulacionCuandoExiste() {
        UUID id = UUID.randomUUID();
        SolicitudRetiroParcial solicitud = new SolicitudRetiroParcial(
                LocalDate.of(2024, 1, 10), "VI", LocalDate.of(2020, 1, 1),
                new BigDecimal("10000000.00"), BigDecimal.ZERO, 0L, 5_000_000L);
        ResultadoSimulacion resultado = new ResultadoSimulacion(CodigoResultado.A00, 5_000_000L,
                Optional.of(LocalDate.of(2024, 1, 10)));
        SimulacionGuardada guardada = new SimulacionGuardada(id, solicitud, resultado);

        BuscarPorId repositorio = idBuscado -> idBuscado.equals(id) ? Optional.of(guardada) : Optional.empty();
        ObtenerSimulacionQueryHandler handler = new ObtenerSimulacionQueryHandler(repositorio);

        SimulacionGuardada obtenida = handler.ejecutar(new ObtenerSimulacionQuery(id));

        assertThat(obtenida).isEqualTo(guardada);
    }

    @Test
    void ejecutarLanzaExcepcionCuandoNoExiste() {
        UUID idInexistente = UUID.randomUUID();
        BuscarPorId repositorio = idBuscado -> Optional.empty();
        ObtenerSimulacionQueryHandler handler = new ObtenerSimulacionQueryHandler(repositorio);

        assertThatThrownBy(() -> handler.ejecutar(new ObtenerSimulacionQuery(idInexistente)))
                .isInstanceOf(SimulacionNoEncontradaException.class);
    }

    /**
     * Implementación mínima del puerto solo para estas pruebas: {@code guardar} no se usa
     * desde el lado de consulta, así que no necesita hacer nada.
     */
    @FunctionalInterface
    private interface BuscarPorId extends SimulacionRepositorioPort {
        @Override
        default void guardar(UUID id, SolicitudRetiroParcial solicitud, ResultadoSimulacion resultado) {
            throw new UnsupportedOperationException("No aplica al lado de consulta");
        }
    }
}
