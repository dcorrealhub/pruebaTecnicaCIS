package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRetiro;
import co.com.proteccion.cis.retiros.domain.model.SimulacionRetiro;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.SimulacionCommandPort;
import co.com.proteccion.cis.retiros.domain.port.SimulacionQueryPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcSimulacionAdapter implements SimulacionCommandPort, SimulacionQueryPort {
    private static final String INSERTAR = """
            INSERT INTO simulaciones_retiro (
                id, id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                saldo_disponible, valor_embargos, valor_matricula, monto_solicitado,
                codigo_resultado, monto_aprobado, fecha_valoracion, creada_en
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String BUSCAR_POR_ID = """
            SELECT id, id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                   saldo_disponible, valor_embargos, valor_matricula, monto_solicitado,
                   codigo_resultado, monto_aprobado, fecha_valoracion, creada_en
            FROM simulaciones_retiro
            WHERE id = ?
            """;

    private static final RowMapper<SimulacionRetiro> MAPEADOR = (rs, rowNum) -> {
        var solicitud = new SolicitudRetiro(
                rs.getString("id_solicitud"),
                rs.getObject("fecha_radicacion", LocalDate.class),
                rs.getString("motivo"),
                rs.getObject("fecha_afiliacion", LocalDate.class),
                rs.getBigDecimal("saldo_disponible"),
                rs.getBigDecimal("valor_embargos"),
                rs.getBigDecimal("valor_matricula"),
                rs.getBigDecimal("monto_solicitado"));
        var resultado = new ResultadoRetiro(
                CodigoResultado.valueOfCodigo(rs.getString("codigo_resultado")),
                rs.getBigDecimal("monto_aprobado"),
                rs.getObject("fecha_valoracion", LocalDate.class));
        return new SimulacionRetiro(
                rs.getObject("id", UUID.class),
                solicitud,
                resultado,
                rs.getObject("creada_en", OffsetDateTime.class).toInstant());
    };

    private final JdbcTemplate jdbc;

    public JdbcSimulacionAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public SimulacionRetiro guardar(SimulacionRetiro simulacion) {
        var solicitud = simulacion.solicitud();
        var resultado = simulacion.resultado();
        jdbc.update(INSERTAR,
                simulacion.id(),
                solicitud.idSolicitud(),
                solicitud.fechaRadicacion(),
                solicitud.motivo(),
                solicitud.fechaAfiliacion(),
                solicitud.saldoDisponible(),
                solicitud.valorEmbargos(),
                solicitud.valorMatricula(),
                solicitud.montoSolicitado(),
                resultado.codigo().codigo(),
                resultado.montoAprobado(),
                resultado.fechaValoracion(),
                OffsetDateTime.ofInstant(simulacion.creadaEn(), ZoneOffset.UTC));
        return simulacion;
    }

    @Override
    public Optional<SimulacionRetiro> buscarPorId(UUID id) {
        return jdbc.query(BUSCAR_POR_ID, MAPEADOR, id).stream().findFirst();
    }
}
