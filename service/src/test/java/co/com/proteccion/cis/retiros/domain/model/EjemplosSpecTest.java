package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.Fuentes;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Ejecuta los ejemplos Gherkin de las reglas tal como están escritos en spec/spec.md, sección 8. */
class EjemplosSpecTest {

    record Ejemplo(String escenario, String[] celdas) {
        @Override
        public String toString() {
            return celdas[0] + " | " + escenario;
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ejemplos")
    void cumpleElEjemplo(Ejemplo ejemplo) {
        String[] c = ejemplo.celdas();
        SolicitudRetiro solicitud = Solicitudes.de(c[1], c[2], c[3], c[4], c[5], c[6], c[7]);

        ResultadoSimulacion r = new SimuladorRetiro().simular(solicitud, Fuentes.calendario());

        String valoracion = r.fechaValoracion() == null ? "-" : r.fechaValoracion().toString();
        assertThat(List.of(r.codigo().name(), r.montoAprobado().toString(), valoracion))
                .containsExactly(c[8], c[9], c[10]);
    }

    @Test
    @DisplayName("Se leyeron todos los ejemplos: un cambio de formato en la spec no puede vaciar esta prueba")
    void leeTodosLosEjemplos() {
        assertThat(ejemplos().count()).isGreaterThanOrEqualTo(38);
    }

    static Stream<Ejemplo> ejemplos() {
        List<Ejemplo> ejemplos = new ArrayList<>();
        String escenario = "";
        for (String linea : Fuentes.lineas("spec/spec.md")) {
            String texto = linea.strip();
            if (texto.startsWith("Esquema del escenario:")) {
                escenario = texto.substring(texto.indexOf(':') + 1).strip();
            } else if (texto.matches("\\| [CS]\\d+ \\|.*")) {
                String[] celdas = texto.substring(1, texto.length() - 1).split("\\|", -1);
                if (celdas.length == 11) {
                    ejemplos.add(new Ejemplo(escenario, Stream.of(celdas).map(String::strip).toArray(String[]::new)));
                }
            }
        }
        return ejemplos.stream();
    }
}
