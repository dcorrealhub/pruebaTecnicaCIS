package co.com.proteccion.cis.retiros;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.CasosDorados.Caso;
import co.com.proteccion.cis.retiros.CasosDorados.Salida;
import co.com.proteccion.cis.retiros.domain.service.CalculadorFechaValoracion;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Ejecuta los 200 casos dorados contra las reglas de producción y deja los resultados para el comparador. */
@DisplayName("Paridad con RETCES01")
class ParidadLegadoTest {

    private static final Path RESULTADOS = Path.of("target/paridad/resultados.csv");

    private final SimuladorRetiro simulador =
            new SimuladorRetiro(new CalculadorFechaValoracion(new CalendarioFestivosCsv()));

    @Test
    @DisplayName("191 casos coinciden y los otros 9 dan exactamente la diferencia aceptada")
    void paridad() throws IOException {
        List<Caso> casos = CasosDorados.leer();
        Map<String, Salida> obtenidos = new LinkedHashMap<>();
        casos.forEach(caso -> obtenidos.put(caso.id(), simular(caso)));
        escribir(obtenidos);

        Map<String, Salida> diferentes = casos.stream()
                .filter(caso -> !obtenidos.get(caso.id()).equals(caso.dorado()))
                .collect(Collectors.toMap(Caso::id, caso -> obtenidos.get(caso.id())));

        assertThat(obtenidos).hasSize(200);
        assertThat(diferentes).hasSize(9).containsExactlyInAnyOrderEntriesOf(CasosDorados.diferenciasAceptadas());
    }

    private Salida simular(Caso caso) {
        var resultado = simulador.simular(caso.solicitud().crear());
        var fecha = resultado.fechaValoracion();
        return new Salida(resultado.codigo().name(), resultado.montoAprobado().toPlainString(),
                fecha == null ? "" : fecha.toString());
    }

    private static void escribir(Map<String, Salida> obtenidos) throws IOException {
        Files.createDirectories(RESULTADOS.getParent());
        Files.writeString(RESULTADOS, obtenidos.entrySet().stream()
                .map(e -> String.join(",", e.getKey(), e.getValue().codigo(), e.getValue().monto(), e.getValue().fecha()))
                .collect(Collectors.joining("\n", "caso_id,codigo,monto_aprobado,fecha_valoracion\n", "\n")));
    }
}
