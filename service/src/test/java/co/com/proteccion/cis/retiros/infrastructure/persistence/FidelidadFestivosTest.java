package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import co.com.proteccion.cis.retiros.soporte.Repositorio;

/** Los recursos empaquetados deben coincidir con sus fuentes en el repositorio. */
class FidelidadFestivosTest {

    private static final String MARCADOR_CTDATA = "**CTDATA FES";
    private static final Pattern FECHA_ISO = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    @Test
    void laTablaDelProgramaCoincideConElCtdataDelRpg() {
        var fuente = Repositorio.lineas("legacy/RETCES01.rpgle");
        // El marcador también aparece en un comentario: la tabla empieza en la línea que comienza con él.
        int inicio = 0;
        while (!fuente.get(inicio).startsWith(MARCADOR_CTDATA)) {
            inicio++;
        }
        Set<LocalDate> delRpg = fuente.stream()
                .skip(inicio + 1L)
                .map(String::trim)
                .filter(linea -> FECHA_ISO.matcher(linea).matches())
                .map(LocalDate::parse)
                .collect(Collectors.toSet());

        Set<LocalDate> empaquetados = CargadorFestivos.cargar(CargadorFestivos.TABLA_DEL_PROGRAMA);

        assertThat(empaquetados).hasSize(36).isEqualTo(delRpg);
    }

    @Test
    void elCalendarioVigenteCoincideConElDeDocs() {
        Set<LocalDate> deDocs = Repositorio.lineas("docs/festivos-colombia-2025-2027.csv").stream()
                .skip(1)
                .filter(linea -> !linea.isBlank())
                .map(linea -> LocalDate.parse(linea.split(",")[0]))
                .collect(Collectors.toSet());

        Set<LocalDate> empaquetados = CargadorFestivos.cargar(CargadorFestivos.CALENDARIO_VIGENTE);

        assertThat(empaquetados).hasSize(53).isEqualTo(deDocs);
    }

    @Test
    void unRecursoInexistenteFalla() {
        assertThatThrownBy(() -> CargadorFestivos.cargar("festivos/no-existe.csv"))
                .isInstanceOf(IllegalStateException.class);
    }
}
