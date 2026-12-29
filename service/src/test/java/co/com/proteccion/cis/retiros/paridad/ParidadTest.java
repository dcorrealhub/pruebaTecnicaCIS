package co.com.proteccion.cis.retiros.paridad;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaAntiguedad;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaEmbargos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaFestivos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaRedondeo;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.soporte.CasoDorado;
import co.com.proteccion.cis.retiros.soporte.CasoDorado.Salida;
import co.com.proteccion.cis.retiros.soporte.FuentesDelReto;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Paridad de los 200 casos dorados contra el dominio (spec, sección 8).
 *
 * <p>Con las políticas aprobadas: 191 casos idénticos y 9 divergencias intencionales. Con todo en modo legado:
 * 200 idénticos.
 */
@Tag("paridad")
class ParidadTest {

    private static final List<CasoDorado> CASOS = FuentesDelReto.casosDorados();
    private static final Map<String, DivergenciaIntencional> DIVERGENCIAS = DivergenciaIntencional.DECLARADAS;
    private static final PoliticasRetiro APROBADAS = PoliticasRetiro.aprobadas();
    private static final PoliticasRetiro LEGADO = PoliticasRetiro.legado();

    private static ResultadoSimulacion simular(CasoDorado caso, PoliticasRetiro politicas) {
        return new SimuladorRetiro(politicas, FuentesDelReto.calendario()).simular(caso.solicitud());
    }

    /** Compara código, monto y fecha. */
    private static boolean coincide(CasoDorado caso, PoliticasRetiro politicas) {
        return Salida.de(simular(caso, politicas)).equals(caso.legado());
    }

    private static List<String> casosQueDifieren(PoliticasRetiro politicas) {
        return CASOS.stream().filter(caso -> !coincide(caso, politicas)).map(CasoDorado::id).toList();
    }

    static Stream<Arguments> casosEnParidad() {
        return CASOS.stream().filter(c -> !DIVERGENCIAS.containsKey(c.id())).map(c -> Arguments.of(c.id(), c));
    }

    static Stream<Arguments> casosDivergentes() {
        return CASOS.stream().filter(c -> DIVERGENCIAS.containsKey(c.id()))
                .map(c -> Arguments.of(c.id(), DIVERGENCIAS.get(c.id()).motivo(), c));
    }

    static Stream<Arguments> todosLosCasos() {
        return CASOS.stream().map(c -> Arguments.of(c.id(), c));
    }

    @Test
    @DisplayName("Conteos de control: 200 casos, 36 festivos del RPG y 53 del calendario")
    void lasFuentesSeLeenCompletas() {
        assertThat(CASOS).hasSize(200).extracting(CasoDorado::id).doesNotHaveDuplicates();
        assertThat(CASOS.stream().collect(Collectors.groupingBy(c -> c.legado().codigo(), Collectors.counting())))
                .isEqualTo(Map.of("A00", 78L, "A01", 109L, "R01", 6L, "R02", 4L, "R04", 3L));
        assertThat(FuentesDelReto.festivosDelRpg()).hasSize(36);
        assertThat(FuentesDelReto.festivosDelCalendario()).hasSize(53);
        assertThat(casosEnParidad()).hasSize(191);
        assertThat(casosDivergentes()).hasSize(9);
    }

    @ParameterizedTest(name = "{0} idéntico al legado")
    @MethodSource("casosEnParidad")
    void paridadExactaConLasPoliticasAprobadas(String id, CasoDorado caso) {
        assertThat(Salida.de(simular(caso, APROBADAS))).isEqualTo(caso.legado());
    }

    @ParameterizedTest(name = "{0} difiere a propósito por {1}")
    @MethodSource("casosDivergentes")
    void divergenciaIntencional(String id, DivergenciaIntencional.Motivo motivo, CasoDorado caso) {
        DivergenciaIntencional divergencia = DIVERGENCIAS.get(id);
        ResultadoSimulacion resultado = simular(caso, APROBADAS);

        assertThat(caso.legado()).as("salida del legado declarada en la spec").isEqualTo(divergencia.legado());
        assertThat(Salida.de(resultado)).as("salida corregida")
                .isEqualTo(divergencia.corregida())
                .isNotEqualTo(caso.legado());
        assertThat(resultado.reglasAplicadas()).as("la explicación señala la regla corregida")
                .anySatisfy(regla -> {
                    assertThat(regla.regla()).isEqualTo(motivo.regla);
                    assertThat(regla.politica()).isEqualTo(motivo.politica);
                });
        assertThat(Salida.de(simular(caso, motivo.revertir.apply(APROBADAS))))
                .as("revertir solo esa política devuelve la salida del legado")
                .isEqualTo(caso.legado());
    }

    @ParameterizedTest(name = "{0} idéntico en modo legado")
    @MethodSource("todosLosCasos")
    void paridadTotalEnModoLegado(String id, CasoDorado caso) {
        assertThat(Salida.de(simular(caso, LEGADO))).isEqualTo(caso.legado());
    }

    static Stream<Arguments> cadaCorreccionPorSeparado() {
        return Stream.of(
                Arguments.of("embargos=RECHAZAR", LEGADO.con(PoliticaEmbargos.RECHAZAR),
                        List.of("C034", "C061", "C170", "C188")),
                Arguments.of("festivos=VIGENTE", LEGADO.con(PoliticaFestivos.VIGENTE),
                        List.of("C024", "C030", "C080", "C109", "C115")),
                Arguments.of("redondeo=PESO_CERCANO", LEGADO.con(PoliticaRedondeo.PESO_CERCANO),
                        List.of("C001", "C005", "C012", "C015", "C018", "C043", "C051", "C055", "C064", "C066", "C078",
                                "C082", "C086", "C094", "C099", "C122", "C128", "C140", "C165", "C195", "C197")),
                Arguments.of("antiguedad=FECHA_EXACTA", LEGADO.con(PoliticaAntiguedad.FECHA_EXACTA),
                        List.of("C014", "C018", "C078", "C132", "C134")),
                Arguments.of("ninguna", LEGADO, List.of()));
    }

    @ParameterizedTest(name = "activar solo {0}")
    @MethodSource("cadaCorreccionPorSeparado")
    void cadaPoliticaCambiaSoloSusCasos(String nombre, PoliticasRetiro politicas, List<String> esperados) {
        assertThat(casosQueDifieren(politicas)).containsExactlyElementsOf(esperados);
    }

    static Stream<Arguments> valoresAlCambiarUnaPolitica() {
        return Stream.of(
                Arguments.of("C034", "embargos=LEGADO", APROBADAS.con(PoliticaEmbargos.LEGADO), "A00", "2612000"),
                Arguments.of("C001", "redondeo=PESO_CERCANO", APROBADAS.con(PoliticaRedondeo.PESO_CERCANO), "A01",
                        "98798322"),
                Arguments.of("C014", "antiguedad=FECHA_EXACTA", APROBADAS.con(PoliticaAntiguedad.FECHA_EXACTA), "R02",
                        "0"));
    }

    @ParameterizedTest(name = "{0} con {1} da {3} por {4}")
    @MethodSource("valoresAlCambiarUnaPolitica")
    void cadaPoliticaDaElValorDeLaSpec(String id, String nombre, PoliticasRetiro politicas, String codigo,
            String monto) {
        CasoDorado caso = CASOS.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
        ResultadoSimulacion resultado = simular(caso, politicas);
        assertThat(resultado.codigo().name()).isEqualTo(codigo);
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(monto);
    }

    @Test
    @DisplayName("Con las políticas aprobadas difieren exactamente las 9 divergencias; deja el detalle en target/")
    void soloDifierenLasDeclaradas() throws IOException {
        List<String> difieren = casosQueDifieren(APROBADAS);
        String detalle = CASOS.stream().map(caso -> {
            Salida nuevo = Salida.de(simular(caso, APROBADAS));
            var divergencia = DIVERGENCIAS.get(caso.id());
            String estado = nuevo.equals(caso.legado()) ? "PARIDAD"
                    : divergencia == null ? "SIN_EXPLICAR" : "DIVERGENCIA_" + divergencia.motivo();
            return String.join(",", caso.id(), estado, texto(caso.legado()), texto(nuevo));
        }).collect(Collectors.joining("\n",
                "caso,estado,legado_codigo,legado_monto,legado_fecha,nuevo_codigo,nuevo_monto,nuevo_fecha\n", "\n"));
        Path salida = Path.of("target", "paridad", "detalle.csv");
        Files.createDirectories(salida.getParent());
        Files.writeString(salida, detalle);
        System.out.printf("PARIDAD: %d casos, %d en paridad, %d divergencias intencionales, %d sin explicar%n",
                CASOS.size(), CASOS.size() - difieren.size(),
                difieren.stream().filter(DIVERGENCIAS::containsKey).count(),
                difieren.stream().filter(id -> !DIVERGENCIAS.containsKey(id)).count());

        assertThat(difieren).containsExactlyInAnyOrderElementsOf(DIVERGENCIAS.keySet());
    }

    private static String texto(Salida salida) {
        return salida.codigo() + "," + salida.monto().toPlainString() + ","
                + (salida.fechaValoracion() == null ? "" : salida.fechaValoracion());
    }
}
