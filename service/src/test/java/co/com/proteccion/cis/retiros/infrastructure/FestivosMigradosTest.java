package co.com.proteccion.cis.retiros.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.Fuentes;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FestivosMigradosTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("Sección 4.2: la tabla tiene los 36 festivos del RPG, sin nombre, y los 53 del CSV")
    void tablaIgualALasFuentes() {
        Map<LocalDate, String> esperados = new HashMap<>(Fuentes.festivosDelCsv());
        Fuentes.festivosDelRpg().forEach(f -> esperados.put(f, null));

        Map<LocalDate, String> cargados = new HashMap<>();
        jdbc.query("SELECT fecha, nombre FROM festivo",
                fila -> { cargados.put(fila.getObject("fecha", LocalDate.class), fila.getString("nombre")); });

        assertThat(cargados).hasSize(89).isEqualTo(esperados);
    }
}
