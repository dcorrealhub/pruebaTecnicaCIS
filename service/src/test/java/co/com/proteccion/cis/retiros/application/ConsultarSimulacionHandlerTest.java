package co.com.proteccion.cis.retiros.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import co.com.proteccion.cis.retiros.application.query.SimulacionDetalle;
import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontradaException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Consulta: simulación por id")
class ConsultarSimulacionHandlerTest {

    private final UUID id = UUID.randomUUID();
    private final SimulacionDetalle detalle =
            new SimulacionDetalle(id, null, "VI", null, null, null, null, null, "A00", null, null, null);
    private final ConsultarSimulacionHandler handler =
            new ConsultarSimulacionHandler(buscado -> Optional.of(detalle).filter(d -> d.id().equals(buscado)));

    @Test
    @DisplayName("Devuelve la simulación del id pedido")
    void existente() {
        assertThat(handler.ejecutar(new ConsultarSimulacionQuery(id))).isEqualTo(detalle);
    }

    @Test
    @DisplayName("Un id inexistente produce R99")
    void inexistente() {
        assertThatExceptionOfType(SimulacionNoEncontradaException.class)
                .isThrownBy(() -> handler.ejecutar(new ConsultarSimulacionQuery(UUID.randomUUID())))
                .satisfies(error -> assertThat(error.codigo()).isEqualTo(CodigoResultado.R99));
    }
}
