package co.com.proteccion.cis.retiros.application.command;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import co.com.proteccion.cis.retiros.domain.model.CalculadoraFechaValoracion;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SaldoNetoSinEmbargo;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiroParcial;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;

class SimularRetiroHandlerTest {

    private final List<Simulacion> guardadas = new ArrayList<>();
    private final SimularRetiroHandler handler = new SimularRetiroHandler(
            new SimuladorRetiroParcial(new SaldoNetoSinEmbargo(), new CalculadoraFechaValoracion(fecha -> false)),
            guardadas::add);

    @Test
    void persisteTambienLosRechazos() {
        var solicitud = new SolicitudRetiro(LocalDate.parse("2025-06-10"), "CA", LocalDate.parse("2020-01-15"),
                new BigDecimal("1000"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100"));

        Simulacion simulacion = handler.ejecutar(solicitud);

        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.R01);
        assertThat(guardadas).containsExactly(simulacion);
    }
}
