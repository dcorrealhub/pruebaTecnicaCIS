package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ejecuta los casos dorados del legado contra el dominio y compara código, monto y fecha.
 */
class ParidadLegadoTest {

    private static final Path CASOS_DORADOS = Path.of("..", "golden", "casos.csv");
    private static final int TOTAL_CASOS = 200;
    private static final int COLUMNAS = 11;

    private final SimuladorRetiro simulador =
            new SimuladorRetiro(new CalendarioFestivosCsv(CalendarioFestivosCsv.TABLA_LEGADO));

    @Test
    @DisplayName("Los 200 casos dorados coinciden en código, monto y fecha")
    void coincideConElLegado() throws IOException {
        List<CasoDorado> casos = leerCasos();

        List<String> diferencias = casos.stream().flatMap(this::comparar).toList();

        assertThat(casos).hasSize(TOTAL_CASOS);
        long casosDistintos = diferencias.stream().map(d -> d.split(" ")[0]).distinct().count();
        System.out.printf("PARIDAD: %d casos, %d coinciden, %d difieren%n",
                casos.size(), casos.size() - casosDistintos, casosDistintos);
        assertThat(diferencias).isEmpty();
    }

    private Stream<String> comparar(CasoDorado caso) {
        ResultadoSimulacion obtenido = simulador.simular(caso.solicitud());
        String fecha = obtenido.fechaValoracion().map(LocalDate::toString).orElse("");
        return Stream.of(
                        diferencia(caso, "código", caso.codigo(), obtenido.codigo().name()),
                        caso.monto().compareTo(obtenido.montoAprobado()) == 0 ? null
                                : diferencia(caso, "monto", caso.monto().toString(), obtenido.montoAprobado().toString()),
                        diferencia(caso, "fecha", caso.fecha(), fecha))
                .filter(Objects::nonNull);
    }

    private static String diferencia(CasoDorado caso, String columna, String esperado, String obtenido) {
        return esperado.equals(obtenido) ? null
                : "%s %s: esperado=%s obtenido=%s".formatted(caso.id(), columna, esperado, obtenido);
    }

    private static List<CasoDorado> leerCasos() throws IOException {
        try (Stream<String> lineas = Files.lines(CASOS_DORADOS)) {
            return lineas.skip(1).filter(linea -> !linea.isBlank()).map(CasoDorado::desde).toList();
        }
    }

    private record CasoDorado(String id, SolicitudRetiro solicitud, String codigo, BigDecimal monto, String fecha) {

        static CasoDorado desde(String linea) {
            // El límite negativo conserva la última columna cuando está vacía, como en los rechazos.
            String[] c = linea.split(",", -1);
            assertThat(c).as(linea).hasSize(COLUMNAS);
            var solicitud = new SolicitudRetiro(LocalDate.parse(c[1]), c[2], LocalDate.parse(c[3]),
                    new BigDecimal(c[4]), new BigDecimal(c[5]), new BigDecimal(c[6]), new BigDecimal(c[7]));
            return new CasoDorado(c[0], solicitud, c[8], new BigDecimal(c[9]), c[10]);
        }
    }
}
