package co.com.proteccion.cis.retiros.paridad;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class ParidadGoldenTest {

    @Test
    void sinFestivosReproduceElLegadoCompleto() {
        assertThat(diferenciasDeFecha(fecha -> false)).isEmpty();
    }

    @Test
    void conCalendarioRealSoloDifierenLasFechasConocidas() {
        assertThat(diferenciasDeFecha(new CalendarioFestivosCsv()))
                .containsExactlyInAnyOrderEntriesOf(CasoGolden.DIFERENCIAS_CONOCIDAS);
    }

    /** Exige paridad total en código y monto y devuelve las diferencias de fecha. */
    private Map<String, CasoGolden.DiferenciaFecha> diferenciasDeFecha(CalendarioFestivos calendario) {
        var simulador = new SimuladorRetiro(calendario);
        Map<String, CasoGolden.DiferenciaFecha> diferencias = new TreeMap<>();
        var casos = CasoGolden.cargar();
        for (CasoGolden caso : casos) {
            ResultadoSimulacion real = simulador.simular(caso.solicitud());
            assertThat(real.codigo()).as("código %s", caso.casoId()).isEqualTo(caso.codigo());
            assertThat(real.montoAprobado()).as("monto %s", caso.casoId()).isEqualByComparingTo(caso.montoAprobado());
            if (!Objects.equals(real.fechaValoracion(), caso.fechaValoracion())) {
                diferencias.put(caso.casoId(),
                        new CasoGolden.DiferenciaFecha(caso.fechaValoracion(), real.fechaValoracion()));
            }
        }
        System.out.printf("Paridad: %d/%d en código y monto, %d/%d en fecha, diferencias de fecha: %s%n",
                casos.size(), casos.size(), casos.size() - diferencias.size(), casos.size(), diferencias.keySet());
        return diferencias;
    }
}
