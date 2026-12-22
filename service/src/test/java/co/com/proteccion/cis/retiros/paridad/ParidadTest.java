package co.com.proteccion.cis.retiros.paridad;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioColombia;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AC-10: ejecuta todos los casos dorados contra el dominio y el calendario reales.
 *
 * <p>Una diferencia solo se acepta si cumple la condición de una decisión del ADR 0002. No se excluye ningún
 * caso ni se nombra ninguno: cualquier otra diferencia hace fallar la prueba. Lo obtenido queda en
 * target/paridad/obtenidos.csv para el comparador de la skill verificar-paridad.
 */
class ParidadTest {

    private static final Path CASOS = Path.of("..", "golden", "casos.csv");
    private static final Path OBTENIDOS = Path.of("target", "paridad", "obtenidos.csv");
    private static final int TOTAL_CASOS = 200;
    private static final int DIFERENCIAS_POR_EMBARGO = 4;
    private static final int DIFERENCIAS_POR_FESTIVO = 5;

    private final CalendarioColombia calendario = new CalendarioColombia();
    private final SimuladorRetiro simulador = new SimuladorRetiro(calendario);

    @Test
    @DisplayName("AC-10: solo difieren los casos cubiertos por el ADR 0002")
    void soloDifiereDondeSeDecidio() throws IOException {
        List<Map<String, String>> casos = leerCasos();
        List<String> obtenidos = new ArrayList<>(List.of("caso_id,codigo,monto_aprobado,fecha_valoracion"));
        List<String> porEmbargo = new ArrayList<>();
        List<String> porFestivo = new ArrayList<>();
        List<String> sinExplicar = new ArrayList<>();

        for (Map<String, String> caso : casos) {
            String esperado = fila(caso.get("caso_id"), caso.get("esperado_codigo"),
                    new BigDecimal(caso.get("esperado_monto_aprobado")), caso.get("esperado_fecha_valoracion"));
            ResultadoSimulacion resultado = ejecutar(caso);
            String obtenido = fila(caso.get("caso_id"), resultado.codigo().name(), resultado.montoAprobado(),
                    Objects.toString(resultado.fechaValoracion(), ""));
            obtenidos.add(obtenido);
            if (!obtenido.equals(esperado)) {
                String diferencia = "esperado " + esperado + " | obtenido " + obtenido;
                if (esPorEmbargo(caso, resultado)) {
                    porEmbargo.add(diferencia);
                } else if (esPorFestivo(caso, resultado)) {
                    porFestivo.add(diferencia);
                } else {
                    sinExplicar.add(diferencia);
                }
            }
        }
        Files.createDirectories(OBTENIDOS.getParent());
        Files.write(OBTENIDOS, obtenidos);
        int diferencias = porEmbargo.size() + porFestivo.size() + sinExplicar.size();
        System.out.printf("PARIDAD: %d de %d casos coinciden; diferencias: %d por embargo, %d por festivo, %d sin explicar%n",
                casos.size() - diferencias, casos.size(), porEmbargo.size(), porFestivo.size(), sinExplicar.size());

        assertThat(casos).hasSize(TOTAL_CASOS);
        assertThat(sinExplicar).isEmpty();
        assertThat(porEmbargo).hasSize(DIFERENCIAS_POR_EMBARGO);
        assertThat(porFestivo).hasSize(DIFERENCIAS_POR_FESTIVO);
    }

    /** ADR 0002, D-1: el embargo supera el saldo y el servicio rechaza con R03. */
    private static boolean esPorEmbargo(Map<String, String> caso, ResultadoSimulacion resultado) {
        return new BigDecimal(caso.get("valor_embargos")).compareTo(new BigDecimal(caso.get("saldo_disponible"))) > 0
                && resultado.codigo() == CodigoResultado.R03;
    }

    /** ADR 0002, D-2: el legado valoró en un festivo; el código y el monto deben seguir iguales. */
    private boolean esPorFestivo(Map<String, String> caso, ResultadoSimulacion resultado) {
        String fechaLegado = caso.get("esperado_fecha_valoracion");
        return resultado.codigo().name().equals(caso.get("esperado_codigo"))
                && resultado.montoAprobado().compareTo(new BigDecimal(caso.get("esperado_monto_aprobado"))) == 0
                && !fechaLegado.isEmpty() && calendario.esFestivo(LocalDate.parse(fechaLegado));
    }

    @ParameterizedTest(name = "radicado {0} -> {1}")
    @CsvSource({"2026-04-30, 2026-05-04", "2026-06-26, 2026-06-30", "2026-10-30, 2026-11-03", "2025-06-27, 2025-07-01"})
    @DisplayName("AC-08, RN-14, RN-15: la fecha corregida es el primer día hábil después del festivo")
    void valoraDespuesDelFestivo(LocalDate radicacion, LocalDate esperada) {
        comprobarValoracion(radicacion, esperada);
    }

    @ParameterizedTest(name = "{0}: radicado {1} -> {2}")
    @CsvSource({"S-6 año sin festivos cargados, 2028-04-28, 2028-05-01", "S-4 sábado anterior al 02/01/2000, 1999-12-31, 2000-01-03"})
    @DisplayName("S-4, S-6: fuera del calendario cargado solo se saltan los fines de semana")
    void valoraFueraDelCalendario(String supuesto, LocalDate radicacion, LocalDate esperada) {
        comprobarValoracion(radicacion, esperada);
    }

    private void comprobarValoracion(LocalDate radicacion, LocalDate esperada) {
        SolicitudRetiro solicitud = new SolicitudRetiro(radicacion, "VI", LocalDate.of(1990, 1, 15),
                new BigDecimal("1000000.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100000"));

        assertThat(simulador.simular(solicitud).fechaValoracion()).isEqualTo(esperada);
    }

    private ResultadoSimulacion ejecutar(Map<String, String> caso) {
        return simulador.simular(new SolicitudRetiro(
                LocalDate.parse(caso.get("fecha_radicacion")), caso.get("motivo"),
                LocalDate.parse(caso.get("fecha_afiliacion")), new BigDecimal(caso.get("saldo_disponible")),
                new BigDecimal(caso.get("valor_embargos")), new BigDecimal(caso.get("valor_matricula")),
                new BigDecimal(caso.get("monto_solicitado"))));
    }

    private static String fila(String caso, String codigo, BigDecimal monto, String fecha) {
        return String.join(",", caso, codigo, monto.toPlainString(), fecha);
    }

    private static List<Map<String, String>> leerCasos() throws IOException {
        List<String> lineas = Files.readAllLines(CASOS);
        String[] columnas = lineas.get(0).replace("\uFEFF", "").split(",");
        return lineas.stream().skip(1).filter(linea -> !linea.isBlank())
                .map(linea -> leerFila(columnas, linea.split(",", -1))).toList();
    }

    private static Map<String, String> leerFila(String[] columnas, String[] valores) {
        Map<String, String> caso = new HashMap<>();
        for (int i = 0; i < columnas.length; i++) {
            caso.put(columnas[i], valores[i]);
        }
        return caso;
    }
}
