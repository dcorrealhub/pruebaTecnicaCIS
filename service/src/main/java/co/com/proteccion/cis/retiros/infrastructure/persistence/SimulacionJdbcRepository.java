package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionVista;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SimulacionJdbcRepository implements RegistroSimulaciones, ConsultaSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion (id, fecha_radicacion, motivo, monto_solicitado, codigo_resultado,
                                    monto_aprobado, fecha_valoracion, creada_en)
            VALUES (:id, :fechaRadicacion, :motivo, :montoSolicitado, :codigoResultado,
                    :montoAprobado, :fechaValoracion, :creadaEn)
            """;

    private static final String BUSCAR = """
            SELECT id, fecha_radicacion, motivo, monto_solicitado, codigo_resultado,
                   monto_aprobado, fecha_valoracion, creada_en
            FROM simulacion
            WHERE id = :id
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public SimulacionJdbcRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Simulacion simulacion) {
        ResultadoSimulacion resultado = simulacion.resultado();
        jdbc.update(INSERTAR, new MapSqlParameterSource()
                .addValue("id", simulacion.id())
                .addValue("fechaRadicacion", simulacion.fechaRadicacion())
                .addValue("motivo", simulacion.motivo())
                .addValue("montoSolicitado", simulacion.montoSolicitado())
                .addValue("codigoResultado", resultado.codigo().name())
                .addValue("montoAprobado", resultado.montoAprobado())
                .addValue("fechaValoracion", resultado.fechaValoracion())
                .addValue("creadaEn", simulacion.creadaEn().atOffset(ZoneOffset.UTC)));
    }

    @Override
    public Optional<SimulacionVista> buscar(UUID id) {
        return jdbc.query(BUSCAR, Map.of("id", id), SimulacionJdbcRepository::mapear).stream().findFirst();
    }

    private static SimulacionVista mapear(ResultSet rs, int fila) throws SQLException {
        return new SimulacionVista(
                rs.getObject("id", UUID.class),
                rs.getObject("fecha_radicacion", LocalDate.class),
                rs.getString("motivo"),
                rs.getBigDecimal("monto_solicitado"),
                CodigoResultado.valueOf(rs.getString("codigo_resultado")),
                rs.getBigDecimal("monto_aprobado"),
                rs.getObject("fecha_valoracion", LocalDate.class),
                rs.getObject("creada_en", OffsetDateTime.class).toInstant());
    }
}
