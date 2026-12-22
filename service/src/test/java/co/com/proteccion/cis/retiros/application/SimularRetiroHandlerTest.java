package co.com.proteccion.cis.retiros.application;

import static co.com.proteccion.cis.retiros.Solicitudes.vivienda;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.CalculadorFechaValoracion;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Comando: simular retiro")
class SimularRetiroHandlerTest {

    private final List<Simulacion> guardadas = new ArrayList<>();
    private final Clock reloj = Clock.fixed(Instant.parse("2025-06-10T15:00:00.123456789Z"), ZoneOffset.UTC);

    private SimularRetiroHandler handler(RepositorioSimulaciones repositorio) {
        var calculador = new CalculadorFechaValoracion(fecha -> {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        });
        return new SimularRetiroHandler(new SimuladorRetiro(calculador), repositorio, reloj);
    }

    @Test
    @DisplayName("Guarda la simulación aprobada y devuelve lo mismo que guardó")
    void guardaAprobada() {
        var solicitud = vivienda().crear();

        var simulacion = handler(guardadas::add).ejecutar(new SimularRetiroCommand(solicitud));

        assertThat(guardadas).containsExactly(simulacion);
        assertThat(simulacion.solicitud()).isEqualTo(solicitud);
        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.A00);
        assertThat(simulacion.fechaCreacion()).isEqualTo("2025-06-10T15:00:00.123456Z");
    }

    @Test
    @DisplayName("Un rechazo de negocio también se guarda")
    void guardaRechazo() {
        handler(guardadas::add).ejecutar(new SimularRetiroCommand(vivienda().motivo("XX").crear()));

        assertThat(guardadas).singleElement()
                .satisfies(s -> assertThat(s.resultado().codigo()).isEqualTo(CodigoResultado.R01));
    }

    @Test
    @DisplayName("Cada simulación tiene un id distinto")
    void idsDistintos() {
        var comando = new SimularRetiroCommand(vivienda().crear());
        var handler = handler(guardadas::add);

        assertThat(handler.ejecutar(comando).id()).isNotEqualTo(handler.ejecutar(comando).id());
    }

    @Test
    @DisplayName("Si falta el calendario no guarda nada")
    void sinCalendario() {
        var comando = new SimularRetiroCommand(vivienda().radicadaEl("2025-06-26").crear());

        assertThatThrownBy(() -> handler(guardadas::add).ejecutar(comando))
                .isInstanceOf(CalendarioNoDisponibleException.class);
        assertThat(guardadas).isEmpty();
    }

    @Test
    @DisplayName("Si el guardado falla, el error se propaga y no se informa una aprobación")
    void falloAlGuardar() {
        var comando = new SimularRetiroCommand(vivienda().crear());

        assertThatThrownBy(() -> handler(s -> {
            throw new IllegalStateException("base no disponible");
        }).ejecutar(comando)).isInstanceOf(IllegalStateException.class);
    }
}
