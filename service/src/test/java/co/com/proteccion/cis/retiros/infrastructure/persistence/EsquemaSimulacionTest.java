package co.com.proteccion.cis.retiros.infrastructure.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class EsquemaSimulacionTest {

    @Autowired
    private JdbcClient jdbc;

    @ParameterizedTest(name = "{0}, saldo {1}, {2}, monto {3}, fecha {4}")
    @CsvSource({"VI, -1, A00, 5, 2025-01-02", "CA, 1, A00, 5, 2025-01-02", "VI, 1, A00, 4, 2025-01-02",
            "VI, 1, A01, 5, 2025-01-02", "VI, 1, A01, -1, 2025-01-02", "VI, 1, A00, 5,", "VI, 1, A00, 5, 2025-01-01",
            "CA, 1, R01, 1,", "CA, 1, R01, 0, 2025-01-02", "VI, 1, R99, 0,", "VI, 1, ZZZ, 0,"})
    @DisplayName("RN-03, RN-11, RN-12, RN-16, S-2: la base de datos rechaza filas incoherentes")
    void rechazaFilasIncoherentes(String motivo, BigDecimal saldo, String codigo, BigDecimal monto, LocalDate fecha) {
        var insercion = jdbc.sql("""
                INSERT INTO simulacion_retiro
                  (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                   valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion)
                VALUES (?, DATE '2025-01-02', ?, DATE '2020-01-01', ?, 0, 0, 5, ?, ?, ?)
                """).params(UUID.randomUUID(), motivo, saldo, codigo, monto, fecha);

        assertThatThrownBy(insercion::update).isInstanceOf(DataIntegrityViolationException.class);
    }
}
