package co.com.proteccion.cis.retiros.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.FechaValoracionFueraDeRangoException;
import co.com.proteccion.cis.retiros.domain.model.SaldoNetoFueraDeRangoException;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.CalculadoraFechaValoracion;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SimularRetiroHandlerTest {

    private static final UUID ID_1 = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID ID_2 = UUID.fromString("00000000-0000-4000-8000-000000000002");

    private final List<Simulacion> guardadas = new ArrayList<>();
    private final SimularRetiroHandler handler = handlerQueGuardaEn(guardadas::add);

    @ParameterizedTest(name = "{4}: motivo {0}, afiliación {1}, embargos {2}, solicitado {3}")
    @DisplayName("RN-15, C-4: guarda la entrada y el resultado con su id, también en los rechazos")
    @CsvSource({
            "VI, 2019-05-20, 0, 500000, A00",
            "VI, 2019-05-20, 0, 1000000, A01",
            "XX, 2019-05-20, 0, 500000, R01",
            "VI, 2025-12-10, 0, 500000, R02",
            "VI, 2019-05-20, 1000000, 500000, R03",
            "VI, 2019-05-20, 0, 0, R04"
    })
    void guardaLaSimulacion(
            String motivo, LocalDate afiliacion, String embargos, String solicitado, CodigoResultado codigo) {
        var solicitud = solicitud("2026-03-10", motivo, afiliacion, "1000000", embargos, solicitado);

        Simulacion simulacion = handler.ejecutar(solicitud);

        assertThat(simulacion.id()).isEqualTo(ID_1);
        assertThat(simulacion.solicitud()).isEqualTo(solicitud);
        assertThat(simulacion.resultado().codigo()).isEqualTo(codigo);
        assertThat(guardadas).containsExactly(simulacion);
    }

    @Test
    @DisplayName("RN-15, C-6: dos envíos con los mismos datos crean dos simulaciones")
    void envioRepetido() {
        var solicitud = solicitud("2026-03-10", "VI", LocalDate.of(2019, 5, 20), "1000000", "0", "500000");

        handler.ejecutar(solicitud);
        handler.ejecutar(solicitud);

        assertThat(guardadas).extracting(Simulacion::id).containsExactly(ID_1, ID_2);
    }

    @Test
    @DisplayName("C-3: si el neto no cabe, no se guarda nada")
    void netoQueNoCabe() {
        var solicitud = solicitud("2026-03-10", "VI", LocalDate.of(2019, 5, 20), "9999999999999.99", "-0.01", "500000");

        assertThatThrownBy(() -> handler.ejecutar(solicitud)).isInstanceOf(SaldoNetoFueraDeRangoException.class);
        assertThat(guardadas).isEmpty();
    }

    @Test
    @DisplayName("C-8: si la fecha de valoración no cabe, no se guarda nada")
    void fechaQueNoCabe() {
        var solicitud = solicitud("9999-12-31", "VI", LocalDate.of(2019, 5, 20), "1000000", "0", "500000");

        assertThatThrownBy(() -> handler.ejecutar(solicitud)).isInstanceOf(FechaValoracionFueraDeRangoException.class);
        assertThat(guardadas).isEmpty();
    }

    @Test
    @DisplayName("RN-15: si falla el guardado, no se devuelve un resultado")
    void falloAlGuardar() {
        var fallo = new IllegalStateException("fallo simulado");
        var handlerConFallo = handlerQueGuardaEn(simulacion -> {
            throw fallo;
        });
        var solicitud = solicitud("2026-03-10", "VI", LocalDate.of(2019, 5, 20), "1000000", "0", "500000");

        assertThatThrownBy(() -> handlerConFallo.ejecutar(solicitud)).isSameAs(fallo);
    }

    private static SimularRetiroHandler handlerQueGuardaEn(RepositorioSimulaciones repositorio) {
        Iterator<UUID> ids = List.of(ID_1, ID_2).iterator();
        var simulador = new SimuladorRetiro(new CalculadoraFechaValoracion(fecha -> false));
        return new SimularRetiroHandler(simulador, repositorio, ids::next);
    }

    private static SolicitudRetiro solicitud(String radicacion, String motivo, LocalDate afiliacion,
            String saldo, String embargos, String solicitado) {
        return new SolicitudRetiro(LocalDate.parse(radicacion), motivo, afiliacion,
                new BigDecimal(saldo), new BigDecimal(embargos), BigDecimal.ZERO, new BigDecimal(solicitado));
    }
}
