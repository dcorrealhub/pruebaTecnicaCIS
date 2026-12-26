package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ConsultaSimulacionesJdbc implements ConsultaSimulaciones {

    private static final String BUSCAR = """
            SELECT id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion,
                fecha_creacion
            FROM simulacion_retiro
            WHERE id = :id""";

    private final JdbcClient jdbc;

    ConsultaSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Simulacion> buscar(UUID id) {
        return jdbc.sql(BUSCAR).param("id", id).query(ConsultaSimulacionesJdbc::leer).optional();
    }

    private static Simulacion leer(ResultSet fila, int numero) throws SQLException {
        return new Simulacion(
                fila.getObject("id", UUID.class),
                new SolicitudRetiro(
                        fila.getObject("fecha_radicacion", LocalDate.class),
                        fila.getString("motivo"),
                        fila.getObject("fecha_afiliacion", LocalDate.class),
                        fila.getBigDecimal("saldo_disponible"),
                        fila.getBigDecimal("valor_embargos"),
                        fila.getBigDecimal("valor_matricula"),
                        fila.getBigDecimal("monto_solicitado")),
                new ResultadoSimulacion(
                        CodigoResultado.valueOf(fila.getString("codigo_resultado")),
                        fila.getBigDecimal("monto_aprobado"),
                        fila.getObject("fecha_valoracion", LocalDate.class)),
                fila.getObject("fecha_creacion", OffsetDateTime.class).toInstant());
    }
}
