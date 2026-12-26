package co.com.proteccion.cis.retiros.application.query;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SimulacionConsultada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConsultarSimulacionHandlerTest {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID INEXISTENTE = UUID.fromString("00000000-0000-4000-8000-000000000000");

    private final SimulacionConsultada guardada =
            new SimulacionConsultada(ID, CodigoResultado.A01, new BigDecimal("900000"), LocalDate.of(2026, 3, 10));
    private final Map<UUID, SimulacionConsultada> almacen = Map.of(ID, guardada);
    private final ConsultarSimulacionHandler handler =
            new ConsultarSimulacionHandler(id -> Optional.ofNullable(almacen.get(id)));

    @Test
    @DisplayName("RN-01: la consulta devuelve la simulación guardada sin cambios")
    void existente() {
        assertThat(handler.ejecutar(ID)).containsSame(guardada);
    }

    @Test
    @DisplayName("RN-01: un id inexistente da un resultado vacío")
    void inexistente() {
        assertThat(handler.ejecutar(INEXISTENTE)).isEmpty();
    }
}
