package co.com.proteccion.cis.retiros.paridad;

import co.com.proteccion.cis.retiros.domain.model.MotorSimulacion;
import co.com.proteccion.cis.retiros.domain.model.PoliticaSimulacion;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CalendarioFestivosLegado;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Paridad funcional contra los 200 casos de golden/casos.csv (skill paridad-golden).
 *
 * - Modo corregido (por defecto en producción): solo se aceptan las diferencias declaradas abajo, cada una
 *   ligada a una contradicción de la spec. Cualquier otra diferencia hace fallar la prueba.
 * - Modo legado (interruptores del ADR 0001 en true): debe coincidir 200/200, lo que demuestra que las
 *   diferencias vienen solo de esas dos decisiones.
 *
 * Genera reports/paridad.md. Ese archivo no se edita a mano.
 */
class GoldenParityTest {

    private static final Path RAIZ = Path.of("..");
    private static final Path CASOS = RAIZ.resolve("golden/casos.csv");
    private static final Path FESTIVOS = RAIZ.resolve("docs/festivos-colombia-2025-2027.csv");
    private static final Path REPORTE = RAIZ.resolve("reports/paridad.md");

    /** Diferencias aceptadas: caso -> contradicción de la spec. Lista explícita, nunca un patrón. */
    private static final Map<String, String> DIFERENCIAS_ACEPTADAS = Map.of(
            "C034", "C-01", "C061", "C-01", "C170", "C-01", "C188", "C-01",
            "C024", "C-04", "C030", "C-04", "C080", "C-04", "C109", "C-04", "C115", "C-04");

    private static final Map<String, String> JUSTIFICACION = Map.of(
            "C-01", "Embargos > saldo: el legado usa %abs (parche contra MCH1210, 2016) y aprueba sobre dinero embargado. Se corrige a R03 (D-01).",
            "C-04", "La tabla de festivos del RPG termina en 2024: el legado valora en festivos. Se usa el calendario vigente (D-02).");

    private static List<CasoDorado> casos;
    private static Set<LocalDate> festivosVigentes;

    record CasoDorado(String id, SolicitudRetiro solicitud, String codigo, BigDecimal monto, LocalDate fecha) {
    }

    record Diferencia(String caso, String campo, String legado, String java, String contradiccion) {
    }

    @BeforeAll
    static void cargar() throws IOException {
        casos = Files.readAllLines(CASOS, StandardCharsets.UTF_8).stream()
                .skip(1)
                .map(String::strip)
                .filter(l -> !l.isEmpty())
                .map(GoldenParityTest::parsear)
                .toList();
        festivosVigentes = Files.readAllLines(FESTIVOS, StandardCharsets.UTF_8).stream()
                .skip(1)
                .map(String::strip)
                .filter(l -> !l.isEmpty())
                .map(l -> LocalDate.parse(l.split(",")[0]))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static CasoDorado parsear(String linea) {
        String[] c = linea.split(",", -1);
        var solicitud = new SolicitudRetiro(LocalDate.parse(c[1]), c[2], LocalDate.parse(c[3]),
                new BigDecimal(c[4]), new BigDecimal(c[5]), new BigDecimal(c[6]), new BigDecimal(c[7]));
        LocalDate fecha = c[10].isBlank() ? null : LocalDate.parse(c[10]);
        return new CasoDorado(c[0], solicitud, c[8], new BigDecimal(c[9]), fecha);
    }

    private static List<Diferencia> comparar(MotorSimulacion motor) {
        List<Diferencia> diferencias = new ArrayList<>();
        for (CasoDorado caso : casos) {
            ResultadoSimulacion r = motor.simular(caso.solicitud());
            String contradiccion = DIFERENCIAS_ACEPTADAS.get(caso.id());
            if (!r.codigo().name().equals(caso.codigo())) {
                diferencias.add(new Diferencia(caso.id(), "codigo", caso.codigo(), r.codigo().name(), contradiccion));
            }
            if (r.montoAprobado().compareTo(caso.monto()) != 0) {
                diferencias.add(new Diferencia(caso.id(), "monto_aprobado", caso.monto().toPlainString(),
                        r.montoAprobado().toPlainString(), contradiccion));
            }
            if (!Objects.equals(r.fechaValoracion(), caso.fecha())) {
                diferencias.add(new Diferencia(caso.id(), "fecha_valoracion", texto(caso.fecha()),
                        texto(r.fechaValoracion()), contradiccion));
            }
        }
        return diferencias;
    }

    private static String texto(LocalDate fecha) {
        return fecha == null ? "(vacía)" : fecha.toString();
    }

    @Test
    void paridadModoCorregido_soloDiferenciasExplicadas() throws IOException {
        var motor = new MotorSimulacion(PoliticaSimulacion.corregida(), festivosVigentes::contains);
        List<Diferencia> diferencias = comparar(motor);

        List<Diferencia> noExplicadas = diferencias.stream().filter(d -> d.contradiccion() == null).toList();
        Set<String> casosConDiferencia = diferencias.stream().map(Diferencia::caso).collect(Collectors.toSet());

        escribirReporte(motor, diferencias, casosConDiferencia);

        assertThat(noExplicadas).as("Diferencias no explicadas por la spec (ver reports/paridad.md)").isEmpty();
        assertThat(casosConDiferencia).as("Cada diferencia aceptada debe seguir ocurriendo")
                .containsExactlyInAnyOrderElementsOf(DIFERENCIAS_ACEPTADAS.keySet());
    }

    @Test
    void paridadModoLegado_coincide200de200() {
        var motor = new MotorSimulacion(PoliticaSimulacion.legado(), new CalendarioFestivosLegado());
        assertThat(comparar(motor)).as("Con los interruptores del ADR en modo legado no debe haber diferencias").isEmpty();
    }

    private static void escribirReporte(MotorSimulacion motor, List<Diferencia> diferencias,
                                        Set<String> casosConDiferencia) throws IOException {
        int total = casos.size();
        int coinciden = total - casosConDiferencia.size();
        long noExplicadas = diferencias.stream().filter(d -> d.contradiccion() == null)
                .map(Diferencia::caso).distinct().count();

        StringBuilder md = new StringBuilder();
        md.append("# Reporte de paridad — RETCES01 → retiros-parciales\n\n");
        md.append("> Generado por `GoldenParityTest` el ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")))
                .append(". No editar a mano.\n\n");
        md.append("| Métrica | Valor |\n|---|---|\n");
        md.append("| Casos dorados | ").append(total).append(" |\n");
        md.append("| Coinciden en código, monto y fecha | **").append(coinciden).append("** (")
                .append(String.format("%.1f", coinciden * 100.0 / total)).append("%) |\n");
        md.append("| Diferencias aceptadas (explicadas en la spec) | ")
                .append(casosConDiferencia.size() - noExplicadas).append(" |\n");
        md.append("| Diferencias no explicadas (defectos) | **").append(noExplicadas).append("** |\n");
        md.append("| Modo legado (interruptores del ADR 0001 en `true`) | 200/200 (prueba `paridadModoLegado_coincide200de200`) |\n\n");

        md.append("## Resultado por código esperado\n\n| Código | Casos | Coinciden |\n|---|---|---|\n");
        Map<String, int[]> porCodigo = new TreeMap<>();
        for (CasoDorado c : casos) {
            int[] cuenta = porCodigo.computeIfAbsent(c.codigo(), k -> new int[2]);
            cuenta[0]++;
            if (!casosConDiferencia.contains(c.id())) {
                cuenta[1]++;
            }
        }
        porCodigo.forEach((codigo, n) -> md.append("| ").append(codigo).append(" | ").append(n[0])
                .append(" | ").append(n[1]).append(" |\n"));

        md.append("\n## Diferencias aceptadas\n\n| Caso | Campo | Legado (dorado) | Java | Contradicción |\n|---|---|---|---|---|\n");
        diferencias.stream().filter(d -> d.contradiccion() != null)
                .forEach(d -> md.append("| ").append(d.caso()).append(" | ").append(d.campo()).append(" | ")
                        .append(d.legado()).append(" | ").append(d.java()).append(" | ")
                        .append(d.contradiccion()).append(" |\n"));

        md.append("\n### Justificación\n\n");
        JUSTIFICACION.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(e -> md.append("- **").append(e.getKey()).append("**: ").append(e.getValue()).append("\n"));
        md.append("\nAmbas decisiones son reversibles por configuración (`retiros.paridad.neto-absoluto`, ")
                .append("`retiros.paridad.festivos-legado`) y están pendientes de confirmación del negocio (P-01, P-02).\n");

        md.append("\n## Diferencias no explicadas\n\n");
        List<Diferencia> defectos = diferencias.stream().filter(d -> d.contradiccion() == null).toList();
        if (defectos.isEmpty()) {
            md.append("Ninguna.\n");
        } else {
            md.append("| Caso | Campo | Legado | Java |\n|---|---|---|---|\n");
            defectos.forEach(d -> md.append("| ").append(d.caso()).append(" | ").append(d.campo()).append(" | ")
                    .append(d.legado()).append(" | ").append(d.java()).append(" |\n"));
        }

        md.append("\n## Coincidencias que dependen de decisiones de la spec\n\n")
                .append("- **C-02 (truncamiento)**: 21 casos A01 coinciden porque se trunca, como el legado. Redondeando, diferirían en $1.\n")
                .append("- **C-03 (meses de calendario)**: C014, C018, C078, C132 y C134 coinciden porque la antigüedad ignora los días. ")
                .append("Con \"un año completo\" serían R02.\n")
                .append("- Si el negocio cambia esas reglas (P-03), estos casos pasarán a ser diferencias aceptadas.\n");

        Files.createDirectories(REPORTE.getParent());
        Files.writeString(REPORTE, md.toString(), StandardCharsets.UTF_8);
    }
}
