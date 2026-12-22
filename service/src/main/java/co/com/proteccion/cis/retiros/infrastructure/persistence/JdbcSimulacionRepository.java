package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepository;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador PostgreSQL del puerto SimulacionRepository. SQL 100% parametrizado. */
@Repository
public class JdbcSimulacionRepository implements SimulacionRepository {

    private static final String INSERTAR = """
            INSERT INTO simulacion_retiro
              (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
               valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion, creada_en)
            VALUES
              (:id, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible, :valorEmbargos,
               :valorMatricula, :montoSolicitado, :codigoResultado, :montoAprobado, :fechaValoracion, :creadaEn)
            """;

    private static final String BUSCAR_POR_ID = """
            SELECT id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                   valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion, creada_en
              FROM simulacion_retiro
             WHERE id = :id
            """;

    private static final RowMapper<Simulacion> MAPPER = (rs, n) -> new Simulacion(
            rs.getObject("id", UUID.class),
            new SolicitudRetiro(
                    rs.getObject("fecha_radicacion", LocalDate.class),
                    rs.getString("motivo"),
                    rs.getObject("fecha_afiliacion", LocalDate.class),
                    rs.getBigDecimal("saldo_disponible"),
                    rs.getBigDecimal("valor_embargos"),
                    rs.getBigDecimal("valor_matricula"),
                    rs.getBigDecimal("monto_solicitado")),
            new ResultadoSimulacion(
                    CodigoResultado.valueOf(rs.getString("codigo_resultado")),
                    rs.getBigDecimal("monto_aprobado"),
                    rs.getObject("fecha_valoracion", LocalDate.class)),
            rs.getObject("creada_en", OffsetDateTime.class));

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcSimulacionRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Simulacion s) {
        SolicitudRetiro sol = s.solicitud();
        ResultadoSimulacion res = s.resultado();
        jdbc.update(INSERTAR, new MapSqlParameterSource()
                .addValue("id", s.id())
                .addValue("fechaRadicacion", sol.fechaRadicacion())
                .addValue("motivo", sol.motivo())
                .addValue("fechaAfiliacion", sol.fechaAfiliacion())
                .addValue("saldoDisponible", sol.saldoDisponible())
                .addValue("valorEmbargos", sol.valorEmbargos())
                .addValue("valorMatricula", sol.valorMatricula())
                .addValue("montoSolicitado", sol.montoSolicitado())
                .addValue("codigoResultado", res.codigo().name())
                .addValue("montoAprobado", res.montoAprobado())
                .addValue("fechaValoracion", res.fechaValoracion(), Types.DATE)
                .addValue("creadaEn", s.creadaEn()));
    }

    @Override
    public Optional<Simulacion> buscarPorId(UUID id) {
        List<Simulacion> resultado = jdbc.query(BUSCAR_POR_ID, new MapSqlParameterSource("id", id), MAPPER);
        return resultado.stream().findFirst();
    }
}
