package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SimulacionConsultada;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Lado de lectura. No lee los datos de entrada (C-7). */
public class ConsultaSimulacionesJdbc implements ConsultaSimulaciones {

    private static final String BUSCAR = """
            SELECT id, codigo_resultado, monto_aprobado, fecha_valoracion
            FROM simulacion_retiro
            WHERE id = :id
            """;

    private final JdbcClient jdbc;

    public ConsultaSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<SimulacionConsultada> buscar(UUID id) {
        return jdbc.sql(BUSCAR).param("id", id).query(ConsultaSimulacionesJdbc::leer).optional();
    }

    private static SimulacionConsultada leer(ResultSet fila, int numeroDeFila) throws SQLException {
        return new SimulacionConsultada(
                fila.getObject("id", UUID.class),
                CodigoResultado.valueOf(fila.getString("codigo_resultado")),
                fila.getBigDecimal("monto_aprobado"),
                fila.getObject("fecha_valoracion", LocalDate.class));
    }
}
