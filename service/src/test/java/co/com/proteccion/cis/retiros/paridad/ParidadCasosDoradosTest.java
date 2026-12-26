package co.com.proteccion.cis.retiros.paridad;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.service.CalculadoraFechaValoracion;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CalendarioFestivosRpg;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Compara los 200 casos dorados con la salida de Java. Los que difieren deben ser exactamente
 * los de la tabla "Diferencias aprobadas" de reports/paridad.md.
 */
class ParidadCasosDoradosTest {

    private static final Path CASOS = Path.of("..", "golden", "casos.csv");
    private static final Path REPORTE = Path.of("..", "reports", "paridad.md");
    private static final Path RESULTADOS = Path.of("target", "paridad", "resultados.csv");
    private static final String SECCION = "## Diferencias aprobadas";
    private static final Pattern FILA_DE_CASO = Pattern.compile("^\\| *(C\\d{3}) *\\|");

    private final SimuladorRetiro simulador =
            new SimuladorRetiro(new CalculadoraFechaValoracion(new CalendarioFestivosRpg()));

    @Test
    @DisplayName("Paridad: los 200 casos coinciden en código, monto y fecha, salvo diferencias aprobadas")
    void paridad() throws IOException {
        List<Map<String, String>> casos = leerCasos();
        assertThat(casos).extracting(caso -> caso.get("caso_id")).hasSize(200).doesNotHaveDuplicates();

        Map<String, ResultadoSimulacion> obtenidos = new LinkedHashMap<>();
        casos.forEach(caso -> obtenidos.put(caso.get("caso_id"), simular(caso)));
        escribirResultados(obtenidos);

        Map<String, String> diferencias = new TreeMap<>();
        for (Map<String, String> caso : casos) {
            String esperado = "%s %s %s".formatted(caso.get("esperado_codigo"),
                    caso.get("esperado_monto_aprobado"), caso.get("esperado_fecha_valoracion"));
            ResultadoSimulacion resultado = obtenidos.get(caso.get("caso_id"));
            String obtenido = "%s %s %s".formatted(resultado.codigo(),
                    resultado.montoAprobado().toPlainString(), fechaOVacio(resultado));
            if (!esperado.equals(obtenido)) {
                diferencias.put(caso.get("caso_id"), "esperado [%s], obtenido [%s]".formatted(esperado, obtenido));
            }
        }

        assertThat(diferencias.keySet())
                .as("Casos que difieren, frente a los aprobados en reports/paridad.md. Detalle: %s", diferencias)
                .isEqualTo(casosAprobados());
    }

    private ResultadoSimulacion simular(Map<String, String> caso) {
        try {
            return simulador.simular(new SolicitudRetiro(
                    LocalDate.parse(caso.get("fecha_radicacion")),
                    caso.get("motivo"),
                    LocalDate.parse(caso.get("fecha_afiliacion")),
                    new BigDecimal(caso.get("saldo_disponible")),
                    new BigDecimal(caso.get("valor_embargos")),
                    new BigDecimal(caso.get("valor_matricula")),
                    new BigDecimal(caso.get("monto_solicitado"))));
        } catch (RuntimeException error) {
            throw new AssertionError("El caso " + caso.get("caso_id") + " no se pudo simular", error);
        }
    }

    private static List<Map<String, String>> leerCasos() throws IOException {
        List<String> lineas = Files.readAllLines(CASOS);
        String[] columnas = lineas.getFirst().split(",");
        List<Map<String, String>> casos = new ArrayList<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] valores = linea.split(",", -1);
            assertThat(valores).as(linea).hasSameSizeAs(columnas);
            Map<String, String> caso = new LinkedHashMap<>();
            for (int i = 0; i < columnas.length; i++) {
                caso.put(columnas[i], valores[i]);
            }
            casos.add(caso);
        }
        return casos;
    }

    private static void escribirResultados(Map<String, ResultadoSimulacion> resultados) throws IOException {
        List<String> lineas = new ArrayList<>(List.of("caso_id,codigo,monto_aprobado,fecha_valoracion"));
        resultados.forEach((id, resultado) -> lineas.add(String.join(",", id, resultado.codigo().name(),
                resultado.montoAprobado().toPlainString(), fechaOVacio(resultado))));
        Files.createDirectories(RESULTADOS.getParent());
        Files.write(RESULTADOS, lineas);
    }

    private static String fechaOVacio(ResultadoSimulacion resultado) {
        return resultado.fechaValoracion() == null ? "" : resultado.fechaValoracion().toString();
    }

    /** Solo cuentan las filas de esa sección: nombrar un caso en otra parte no lo exime. */
    private static Set<String> casosAprobados() throws IOException {
        List<String> lineas = Files.readAllLines(REPORTE);
        assertThat(lineas).as("Falta la sección de diferencias en el reporte").contains(SECCION);
        return lineas.stream()
                .dropWhile(linea -> !linea.equals(SECCION))
                .skip(1)
                .takeWhile(linea -> !linea.startsWith("## "))
                .map(FILA_DE_CASO::matcher)
                .filter(fila -> fila.find())
                .map(fila -> fila.group(1))
                .collect(Collectors.toSet());
    }
}
