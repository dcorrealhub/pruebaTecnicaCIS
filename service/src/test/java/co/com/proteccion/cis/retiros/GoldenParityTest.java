package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoldenParityTest {
    private static final String ENCABEZADO = "caso_id,fecha_radicacion,motivo,fecha_afiliacion,"
            + "saldo_disponible,valor_embargos,valor_matricula,monto_solicitado,"
            + "esperado_codigo,esperado_monto_aprobado,esperado_fecha_valoracion";

    @Test
    void reproduceTodosLosCasosDelCsvDorado() throws IOException {
        List<String> lineas = Files.readAllLines(ubicacionCsv(), StandardCharsets.UTF_8);
        assertTrue(lineas.size() > 0, "El CSV dorado no contiene encabezado.");
        assertEquals(ENCABEZADO, lineas.getFirst(), "El formato del oráculo cambió.");

        List<String> diferencias = new ArrayList<>();
        SimuladorRetiro simulador = new SimuladorRetiro();
        int ejecutados = 0;

        for (int indice = 1; indice < lineas.size(); indice++) {
            if (lineas.get(indice).isBlank()) {
                continue;
            }
            String[] columnas = lineas.get(indice).split(",", -1);
            assertEquals(11, columnas.length, "Fila CSV inválida en línea " + (indice + 1));

            var solicitud = new SolicitudRetiro(
                    columnas[0],
                    LocalDate.parse(columnas[1]),
                    columnas[2],
                    LocalDate.parse(columnas[3]),
                    new BigDecimal(columnas[4]),
                    new BigDecimal(columnas[5]),
                    new BigDecimal(columnas[6]),
                    new BigDecimal(columnas[7]));
            var esperadoCodigo = columnas[8];
            var esperadoMonto = new BigDecimal(columnas[9]);
            LocalDate esperadoFecha = columnas[10].isBlank()
                    ? null
                    : LocalDate.parse(columnas[10]);
            var actual = simulador.simular(solicitud);
            ejecutados++;

            boolean codigoCoincide = esperadoCodigo.equals(actual.codigo().codigo());
            boolean montoCoincide = esperadoMonto.compareTo(actual.montoAprobado()) == 0;
            boolean fechaCoincide = java.util.Objects.equals(esperadoFecha, actual.fechaValoracion());
            if (!codigoCoincide || !montoCoincide || !fechaCoincide) {
                diferencias.add("%s: código esperado=%s actual=%s; monto esperado=%s actual=%s; "
                                .formatted(columnas[0], esperadoCodigo, actual.codigo().codigo(),
                                        esperadoMonto.toPlainString(), actual.montoAprobado().toPlainString())
                        + "fecha esperada=%s actual=%s".formatted(esperadoFecha, actual.fechaValoracion()));
            }
        }

        assertEquals(200, ejecutados, "La prueba debe ejecutar las 200 filas doradas.");
        assertTrue(diferencias.isEmpty(), () -> "Diferencias de paridad (" + diferencias.size() + "):\n"
                + String.join("\n", diferencias));
    }

    private Path ubicacionCsv() {
        List<Path> candidatos = List.of(
                Path.of("golden", "casos.csv"),
                Path.of("..", "golden", "casos.csv"));
        return candidatos.stream()
                .filter(Files::isRegularFile)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró golden/casos.csv desde el directorio de ejecución."));
    }
}
