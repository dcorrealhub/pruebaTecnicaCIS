package co.com.proteccion.cis.retiros.infrastructure.calendario;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.soporte.FuentesDelReto;
import java.time.LocalDate;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** El calendario del servicio debe ser igual a las fuentes originales, sin copias desactualizadas. */
@Tag("RN-09")
class CalendarioFestivosCsvTest {

    private final CalendarioFestivosCsv calendario = new CalendarioFestivosCsv();

    @Test
    void laTablaDelLegadoEsLaDelRpg() {
        assertThat(calendario.tablaLegado()).containsExactlyInAnyOrderElementsOf(FuentesDelReto.festivosDelRpg());
    }

    @Test
    void elCalendarioVigenteUneElRpgYElCsvDeReferencia() {
        Set<LocalDate> cargados = new TreeSet<>();
        for (int anio = 2023; anio <= 2027; anio++) {
            cargados.addAll(calendario.festivosDe(anio).orElseThrow());
        }
        Set<LocalDate> esperados = FuentesDelReto.festivosDelRpg();
        esperados.addAll(FuentesDelReto.festivosDelCalendario());
        assertThat(cargados).isEqualTo(esperados);
    }

    @Test
    @Tag("RN-11")
    void unAnioSinDatosNoEsUnAnioSinFestivos() {
        assertThat(calendario.festivosDe(2022)).isEmpty();
        assertThat(calendario.festivosDe(2028)).isEmpty();
    }
}
