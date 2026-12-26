package co.com.proteccion.cis.retiros.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.Fuentes;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import co.com.proteccion.cis.retiros.application.query.SimulacionNoEncontrada;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponible;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.model.Solicitudes;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** RN-13 sin Spring ni base de datos: los puertos se reemplazan por un mapa. */
class HandlersTest {

    private final Map<UUID, Simulacion> guardadas = new LinkedHashMap<>();
    private final Clock reloj = Clock.fixed(Instant.parse("2026-01-15T14:30:00.123456789Z"), ZoneOffset.UTC);
    private final SimularRetiroHandler comando = new SimularRetiroHandler(
            new SimuladorRetiro(), Fuentes::calendario, s -> guardadas.put(s.id(), s), reloj);
    private final ConsultarSimulacionHandler consulta =
            new ConsultarSimulacionHandler(id -> Optional.ofNullable(guardadas.get(id)));

    @Test
    @DisplayName("El comando guarda exactamente lo que devuelve, con la fecha del reloj en milisegundos")
    void guardaLoQueDevuelve() {
        Simulacion simulacion = comando.manejar(new SimularRetiroCommand(Solicitudes.vivienda("1000", "0", "901")));

        assertThat(guardadas.values()).containsExactly(simulacion);
        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.A01);
        assertThat(simulacion.fechaCreacion()).isEqualTo("2026-01-15T14:30:00.123Z");
    }

    @Test
    @DisplayName("RN-13: un rechazo también se guarda")
    void guardaLosRechazos() {
        Simulacion simulacion = comando.manejar(new SimularRetiroCommand(Solicitudes.vivienda("1000", "0", "0")));

        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.R04);
        assertThat(guardadas).containsKey(simulacion.id());
    }

    @Test
    @DisplayName("RN-11: si falta el calendario no se guarda nada")
    void sinCalendarioNoGuarda() {
        SolicitudRetiro solicitud = Solicitudes.de("2027-12-31", "VI", "2020-01-01", "1000", "0", "0", "100");

        assertThatThrownBy(() -> comando.manejar(new SimularRetiroCommand(solicitud)))
                .isInstanceOf(CalendarioNoDisponible.class);
        assertThat(guardadas).isEmpty();
    }

    @Test
    @DisplayName("La consulta devuelve lo guardado y no recalcula, aunque hoy el resultado fuera otro")
    void consultaNoRecalcula() {
        UUID id = UUID.randomUUID();
        Simulacion antigua = new Simulacion(id, Solicitudes.vivienda("1000", "0", "100"),
                new ResultadoSimulacion(CodigoResultado.A01, new BigDecimal("7"), LocalDate.parse("2020-01-01")),
                reloj.instant());
        guardadas.put(id, antigua);

        assertThat(consulta.manejar(new ConsultarSimulacionQuery(id))).isEqualTo(antigua);
    }

    @Test
    @DisplayName("RN-13: consultar un identificador que no existe falla")
    void consultaInexistente() {
        assertThatThrownBy(() -> consulta.manejar(new ConsultarSimulacionQuery(UUID.randomUUID())))
                .isInstanceOf(SimulacionNoEncontrada.class);
    }
}
