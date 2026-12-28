package co.com.proteccion.cis.retiros.infrastructure.calendario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CalendarioFestivosCsvTest {

    @Test
    void laCopiaDelRecursoEsIdenticaALaReferencia() throws IOException {
        var nombre = "festivos-colombia-2025-2027.csv";
        assertThat(Files.mismatch(Path.of("src/main/resources", nombre), Path.of("..", "docs", nombre)))
                .isEqualTo(-1L);
    }

    @Test
    void anioNoCubiertoLanza() {
        var calendario = new CalendarioFestivosCsv();

        assertThat(calendario.esFestivo(LocalDate.parse("2025-01-01"))).isTrue();
        assertThat(calendario.esFestivo(LocalDate.parse("2025-01-02"))).isFalse();
        assertThatThrownBy(() -> calendario.esFestivo(LocalDate.parse("2024-12-25")))
                .isInstanceOf(CalendarioNoDisponibleException.class);
        assertThatThrownBy(() -> calendario.esFestivo(LocalDate.parse("2028-01-01")))
                .isInstanceOf(CalendarioNoDisponibleException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-existe.csv", "festivos-vacio.csv", "festivos-fecha-invalida.csv"})
    void recursoAusenteVacioOInvalidoFallaAlConstruir(String recurso) {
        assertThatThrownBy(() -> new CalendarioFestivosCsv(recurso)).isInstanceOf(IllegalStateException.class);
    }
}
