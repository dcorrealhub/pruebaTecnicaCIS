package co.com.proteccion.cis.retiros.paridad;

import co.com.proteccion.cis.retiros.domain.model.ReglaEducacion;
import co.com.proteccion.cis.retiros.domain.model.ReglaVivienda;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ejecuta los casos dorados del legado y exige que las diferencias sean exactamente las de la spec, sección 8.
 * Escribe la salida en {@code target/paridad/obtenido.csv} para la skill {@code verificar-paridad}.
 */
class ParidadLegadoTest {

    private static final Path CASOS = Path.of("../golden/casos.csv");
    private static final Path OBTENIDO = Path.of("target/paridad/obtenido.csv");
    private static final int COLUMNAS_ENTRADA = 8;

    /** Lista cerrada: D1 rechaza con R03; D2 solo cambia la fecha de valoración. */
    private static final Map<String, String> DIFERENCIAS_ACEPTADAS = Map.of(
            "C034", "R03,0,",
            "C061", "R03,0,",
            "C170", "R03,0,",
            "C188", "R03,0,",
            "C024", "A01,7755000,2026-05-04",
            "C030", "A00,31824000,2026-06-30",
            "C080", "A01,17963000,2026-11-03",
            "C109", "A00,48942000,2025-07-01",
            "C115", "A01,2559000,2026-06-30");

    private final SimuladorRetiro simulador =
            new SimuladorRetiro(List.of(new ReglaVivienda(), new ReglaEducacion()));
    private final CalendarioFestivosCsv calendario =
            new CalendarioFestivosCsv("/festivos-colombia-2025-2027.csv");

    @Test
    @DisplayName("191 de 200 casos iguales y exactamente 9 diferencias explicadas (D1 y D2)")
    void paridadConElLegado() throws IOException {
        List<String> lineas = Files.readAllLines(CASOS);
        List<String> casos = lineas.subList(1, lineas.size());
        List<String> salida = new ArrayList<>(List.of("caso_id,codigo_resultado,monto_aprobado,fecha_valoracion"));
        Map<String, String> diferencias = new TreeMap<>();

        for (String caso : casos) {
            String[] campos = caso.split(",", COLUMNAS_ENTRADA + 1);
            String obtenido = simular(campos);
            salida.add(campos[0] + "," + obtenido);
            if (!obtenido.equals(campos[COLUMNAS_ENTRADA])) {
                diferencias.put(campos[0], obtenido);
            }
        }
        Files.createDirectories(OBTENIDO.getParent());
        Files.write(OBTENIDO, salida);

        assertThat(casos).hasSize(200);
        assertThat(diferencias).containsExactlyInAnyOrderEntriesOf(DIFERENCIAS_ACEPTADAS);
        assertThat(casos.size() - diferencias.size()).isEqualTo(191);
    }

    private String simular(String[] campos) {
        var resultado = simulador.simular(new SolicitudRetiro(
                LocalDate.parse(campos[1]), campos[2], LocalDate.parse(campos[3]),
                new BigDecimal(campos[4]), new BigDecimal(campos[5]),
                new BigDecimal(campos[6]), new BigDecimal(campos[7])), calendario::esFestivo);
        String fecha = resultado.fechaValoracion() == null ? "" : resultado.fechaValoracion().toString();
        return resultado.codigoResultado() + "," + resultado.montoAprobado().toPlainString() + "," + fecha;
    }
}
