package co.com.proteccion.cis.retiros.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SimularRetiroHandlerTest {

    private final List<Simulacion> guardadas = new ArrayList<>();
    private final Clock reloj = Clock.fixed(Instant.parse("2026-03-10T12:00:00.123456789Z"), ZoneOffset.UTC);

    private SimularRetiroHandler handler(CalendarioFestivos calendario) {
        return new SimularRetiroHandler(new SimuladorRetiro(calendario), guardadas::add, reloj);
    }

    private static SimularRetiroCommand comando(String fecha, String motivo) {
        return new SimularRetiroCommand(new SolicitudRetiro(LocalDate.parse(fecha), motivo,
                LocalDate.parse("2020-01-01"), new BigDecimal("1000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("500")));
    }

    @Test
    void guardaLoMismoQueDevuelve() {
        Simulacion simulacion = handler(fecha -> false).ejecutar(comando("2026-03-10", "VI"));

        assertThat(guardadas).containsExactly(simulacion);
        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.A00);
        assertThat(simulacion.creadaEn()).isEqualTo(Instant.parse("2026-03-10T12:00:00.123456Z"));
        assertThat(simulacion).hasToString("Simulacion[id=" + simulacion.id() + ", codigo=A00]");
    }

    @Test
    void guardaTambienLosRechazos() {
        Simulacion simulacion = handler(fecha -> false).ejecutar(comando("2026-03-10", "CA"));

        assertThat(guardadas).containsExactly(simulacion);
        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.R01);
    }

    @Test
    void noGuardaSiNoHayCalendario() {
        SimularRetiroHandler handler = handler(fecha -> {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        });

        assertThatThrownBy(() -> handler.ejecutar(comando("2030-03-26", "VI")))
                .isInstanceOf(CalendarioNoDisponibleException.class);
        assertThat(guardadas).isEmpty();
    }
}
