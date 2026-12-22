package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El servicio no comparte estado entre peticiones ni actualiza filas. Esta prueba lo protege: si alguien
 * agrega estado a un componente, los resultados se mezclarían entre hilos.
 */
@SpringBootTest
@ActiveProfiles("test")
class SimulacionesConcurrentesTest {

    private static final int HILOS = 32;

    @Autowired
    private SimularRetiroHandler simular;

    @Autowired
    private ConsultarSimulacionHandler consultar;

    @Test
    @DisplayName("Concurrencia: cada petición simultánea conserva su propio resultado")
    void noMezclaResultados() throws Exception {
        CyclicBarrier salida = new CyclicBarrier(HILOS);
        List<Future<Simulacion>> futuros = new ArrayList<>();
        ExecutorService hilos = Executors.newFixedThreadPool(HILOS);
        try {
            for (int i = 1; i <= HILOS; i++) {
                SolicitudRetiro solicitud = solicitud(i);
                futuros.add(hilos.submit(() -> {
                    salida.await(10, TimeUnit.SECONDS);
                    return simular.ejecutar(solicitud);
                }));
            }
            for (int i = 1; i <= HILOS; i++) {
                Simulacion simulacion = futuros.get(i - 1).get(30, TimeUnit.SECONDS);
                assertThat(simulacion.resultado().montoAprobado()).isEqualByComparingTo(BigDecimal.valueOf(i * 900L));
                assertThat(consultar.ejecutar(simulacion.id())).get()
                        .extracting(guardada -> guardada.resultado().montoAprobado().intValueExact()).isEqualTo(i * 900);
            }
        } finally {
            hilos.shutdownNow();
        }
        assertThat(futuros).extracting(futuro -> futuro.get().id()).doesNotHaveDuplicates();
    }

    /** Saldo de i mil pesos: el máximo es i por 900, distinto en cada hilo. */
    private static SolicitudRetiro solicitud(int i) {
        return new SolicitudRetiro(LocalDate.of(2025, 3, 10), "VI", LocalDate.of(2020, 1, 15),
                BigDecimal.valueOf(i * 1000L), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("9999999"));
    }
}
