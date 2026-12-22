package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.infrastructure.persistence.CalendarioFestivosLegadoAdapter;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ejecuta los 200 casos de golden/casos.csv contra {@link RetiroParcialSimulador} y reporta
 * coincidencias en reports/paridad.md (Reto 3 del README). No es una prueba unitaria más:
 * su propósito es generar evidencia reproducible de paridad, no solo verificar un caso.
 */
class ParidadRetiroParcialTest {

    private static final String RUTA_CASOS_DORADOS = "/golden/casos.csv";
    private static final Path RUTA_REPORTE = Path.of("..", "reports", "paridad.md");

    @Test
    void ejecutaLos200CasosDoradosYReportaCoincidencias() throws IOException {
        List<CasoDorado> casos = cargarCasosDorados();
        assertThat(casos).hasSize(200);

        RetiroParcialSimulador simulador = new RetiroParcialSimulador(new CalendarioFestivosLegadoAdapter());
        List<ResultadoCaso> resultados = new ArrayList<>();

        for (CasoDorado caso : casos) {
            ResultadoSimulacion obtenido = simulador.simular(caso.aSolicitud());
            resultados.add(ResultadoCaso.comparar(caso, obtenido));
        }

        long coincidencias = resultados.stream().filter(ResultadoCaso::coincideCompleto).count();
        List<ResultadoCaso> diferencias = resultados.stream().filter(r -> !r.coincideCompleto()).toList();

        escribirReporte(resultados.size(), coincidencias, diferencias);

        assertThat(diferencias)
                .as("Diferencias contra golden/casos.csv (ver reports/paridad.md para el detalle)")
                .isEmpty();
    }

    private List<CasoDorado> cargarCasosDorados() throws IOException {
        List<CasoDorado> casos = new ArrayList<>();
        try (InputStream entrada = getClass().getResourceAsStream(RUTA_CASOS_DORADOS)) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontró " + RUTA_CASOS_DORADOS + " en el classpath de pruebas");
            }
            try (BufferedReader lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
                String linea = lector.readLine(); // encabezado
                while ((linea = lector.readLine()) != null) {
                    if (!linea.isBlank()) {
                        casos.add(CasoDorado.desdeLineaCsv(linea));
                    }
                }
            }
        }
        return casos;
    }

    private void escribirReporte(int total, long coincidencias, List<ResultadoCaso> diferencias) {
        StringBuilder reporte = new StringBuilder();
        reporte.append("# Reporte de paridad — RETCES01 vs. microservicio\n\n");
        reporte.append("> Generado automáticamente por `ParidadRetiroParcialTest` en cada ejecución de `mvn test`.\n\n");
        reporte.append("- Casos ejecutados: ").append(total).append("\n");
        reporte.append("- Coincidencias: ").append(coincidencias).append("/").append(total).append("\n");
        reporte.append("- Porcentaje de paridad: ")
                .append(String.format("%.1f%%", 100.0 * coincidencias / total)).append("\n\n");

        if (diferencias.isEmpty()) {
            reporte.append("Paridad del 100% contra los 200 casos dorados. No hay diferencias que explicar.\n");
        } else {
            reporte.append("## Diferencias\n\n");
            reporte.append("| caso_id | campo | esperado | obtenido |\n");
            reporte.append("| --- | --- | --- | --- |\n");
            for (ResultadoCaso diferencia : diferencias) {
                diferencia.describirFilas(reporte);
            }
        }

        try {
            Files.createDirectories(RUTA_REPORTE.getParent());
            Files.writeString(RUTA_REPORTE, reporte.toString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private record CasoDorado(
            String casoId,
            LocalDate fechaRadicacion,
            String motivo,
            LocalDate fechaAfiliacion,
            BigDecimal saldoDisponible,
            BigDecimal valorEmbargos,
            long valorMatricula,
            long montoSolicitado,
            String codigoEsperado,
            long montoEsperado,
            String fechaEsperadaTexto
    ) {

        static CasoDorado desdeLineaCsv(String linea) {
            String[] columnas = linea.split(",", -1);
            return new CasoDorado(
                    columnas[0],
                    LocalDate.parse(columnas[1]),
                    columnas[2],
                    LocalDate.parse(columnas[3]),
                    new BigDecimal(columnas[4]),
                    new BigDecimal(columnas[5]),
                    Long.parseLong(columnas[6]),
                    Long.parseLong(columnas[7]),
                    columnas[8],
                    Long.parseLong(columnas[9]),
                    columnas[10]
            );
        }

        SolicitudRetiroParcial aSolicitud() {
            return new SolicitudRetiroParcial(
                    fechaRadicacion, motivo, fechaAfiliacion, saldoDisponible, valorEmbargos,
                    valorMatricula, montoSolicitado
            );
        }
    }

    private record ResultadoCaso(
            CasoDorado caso,
            boolean codigoCoincide,
            boolean montoCoincide,
            boolean fechaCoincide,
            String codigoObtenido,
            long montoObtenido,
            String fechaObtenidaTexto
    ) {

        static ResultadoCaso comparar(CasoDorado caso, ResultadoSimulacion obtenido) {
            String codigoObtenido = obtenido.codigoResultado().name();
            long montoObtenido = obtenido.montoAprobado();
            String fechaObtenidaTexto = obtenido.fechaValoracion().map(LocalDate::toString).orElse("");

            return new ResultadoCaso(
                    caso,
                    codigoObtenido.equals(caso.codigoEsperado()),
                    montoObtenido == caso.montoEsperado(),
                    fechaObtenidaTexto.equals(caso.fechaEsperadaTexto()),
                    codigoObtenido,
                    montoObtenido,
                    fechaObtenidaTexto
            );
        }

        boolean coincideCompleto() {
            return codigoCoincide && montoCoincide && fechaCoincide;
        }

        void describirFilas(StringBuilder reporte) {
            if (!codigoCoincide) {
                reporte.append("| ").append(caso.casoId()).append(" | codigoResultado | ")
                        .append(caso.codigoEsperado()).append(" | ").append(codigoObtenido).append(" |\n");
            }
            if (!montoCoincide) {
                reporte.append("| ").append(caso.casoId()).append(" | montoAprobado | ")
                        .append(caso.montoEsperado()).append(" | ").append(montoObtenido).append(" |\n");
            }
            if (!fechaCoincide) {
                reporte.append("| ").append(caso.casoId()).append(" | fechaValoracion | ")
                        .append(caso.fechaEsperadaTexto()).append(" | ").append(fechaObtenidaTexto).append(" |\n");
            }
        }
    }
}
