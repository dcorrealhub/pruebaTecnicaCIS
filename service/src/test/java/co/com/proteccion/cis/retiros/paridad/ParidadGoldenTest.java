package co.com.proteccion.cis.retiros.paridad;

import static co.com.proteccion.cis.retiros.infrastructure.persistence.CargadorFestivos.CALENDARIO_VIGENTE;
import static co.com.proteccion.cis.retiros.infrastructure.persistence.CargadorFestivos.TABLA_DEL_PROGRAMA;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import co.com.proteccion.cis.retiros.domain.model.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.model.SaldoNetoSinEmbargo;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CargadorFestivos;
import co.com.proteccion.cis.retiros.soporte.Repositorio;

class ParidadGoldenTest {

    private static final int CASOS_DORADOS = 200;
    private static final int FESTIVOS_LEGADO = 36;
    private static final int FESTIVOS_OBJETIVO = 89;
    private static final String REPORTE_VERSIONADO = "reports/paridad.md";
    private static final String COMANDO_DE_COPIA = "cp service/target/paridad.md reports/paridad.md";

    private static List<CasoDorado> casos;
    private static EjecucionModo legado;
    private static EjecucionModo objetivo;

    @BeforeAll
    static void ejecutarAmbosModos() {
        casos = CasoDorado.leerTodos();
        Set<LocalDate> delPrograma = CargadorFestivos.cargar(TABLA_DEL_PROGRAMA);
        Set<LocalDate> vigentes = Stream
                .concat(delPrograma.stream(), CargadorFestivos.cargar(CALENDARIO_VIGENTE).stream())
                .collect(Collectors.toUnmodifiableSet());
        legado = EjecucionModo.ejecutar("legado", casos, delPrograma,
                new SaldoNetoLegado(), new CalendarioLegado(delPrograma));
        objetivo = EjecucionModo.ejecutar("objetivo", casos, vigentes,
                new SaldoNetoSinEmbargo(), new CalendarioFestivos(vigentes));
    }

    @Test
    void leeTodosLosCasosDorados() {
        assertThat(casos).extracting(CasoDorado::id).hasSize(CASOS_DORADOS).doesNotHaveDuplicates();
    }

    @Test
    void cadaModoCargaSusFestivos() {
        assertThat(legado.festivos()).isEqualTo(FESTIVOS_LEGADO);
        assertThat(objetivo.festivos()).isEqualTo(FESTIVOS_OBJETIVO);
    }

    @Test
    void elModoLegadoCoincideEnTodosLosCasos() {
        assertThat(legado.diferencias()).isEmpty();
        assertThat(legado.coincidencias()).isEqualTo(CASOS_DORADOS);
    }

    @Test
    void elModoObjetivoSoloDifiereEnLoQueAutorizaLaSpec() {
        Map<String, Salida> obtenidas = objetivo.diferencias().stream().collect(Collectors.toMap(
                EjecucionModo.Diferencia::caso, EjecucionModo.Diferencia::obtenida));
        Map<String, Salida> autorizadas = DiferenciaIntencional.POR_CASO.entrySet().stream().collect(
                Collectors.toMap(Map.Entry::getKey, entrada -> entrada.getValue().prediccion()));

        assertThat(obtenidas).containsExactlyInAnyOrderEntriesOf(autorizadas);
        assertThat(objetivo.coincidencias()).isEqualTo(191);
    }

    @Test
    void elReporteVersionadoEstaAlDia() throws IOException {
        String generado = ReporteParidad.generar(List.of(legado, objetivo));
        Files.writeString(Repositorio.carpetaTarget().resolve("paridad.md"), generado, StandardCharsets.UTF_8);
        Path versionado = Repositorio.raiz().resolve(REPORTE_VERSIONADO);

        String actual = Files.exists(versionado) ? Files.readString(versionado, StandardCharsets.UTF_8) : "";

        // Git puede entregar el archivo con CRLF en Windows.
        assertThat(actual.replace("\r\n", "\n"))
                .withFailMessage("%s está desactualizado. Desde la raíz del repositorio ejecuta: %s",
                        REPORTE_VERSIONADO, COMANDO_DE_COPIA)
                .isEqualTo(generado);
    }
}
