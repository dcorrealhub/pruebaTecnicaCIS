package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionGuardada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiroParcial;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepositorioPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcSimulacionRepositorioAdapter implements SimulacionRepositorioPort {

    private final JdbcTemplate jdbcTemplate;

    public JdbcSimulacionRepositorioAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void guardar(UUID id, SolicitudRetiroParcial solicitud, ResultadoSimulacion resultado) {
        jdbcTemplate.update("""
                        INSERT INTO simulaciones (
                            id, fecha_radicacion, motivo_solicitado, fecha_afiliacion, saldo_disponible,
                            valor_embargos, valor_matricula, monto_solicitado, codigo_resultado,
                            monto_aprobado, fecha_valoracion
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                id,
                Date.valueOf(solicitud.fechaRadicacion()),
                solicitud.motivoSolicitado(),
                Date.valueOf(solicitud.fechaAfiliacion()),
                solicitud.saldoDisponible(),
                solicitud.valorEmbargos(),
                solicitud.valorMatricula(),
                solicitud.montoSolicitado(),
                resultado.codigoResultado().name(),
                resultado.montoAprobado(),
                resultado.fechaValoracion().map(Date::valueOf).orElse(null)
        );
    }

    @Override
    public Optional<SimulacionGuardada> buscarPorId(UUID id) {
        List<SimulacionGuardada> filas = jdbcTemplate.query(
                "SELECT * FROM simulaciones WHERE id = ?",
                (resultSet, numeroFila) -> new SimulacionGuardada(
                        id,
                        new SolicitudRetiroParcial(
                                resultSet.getDate("fecha_radicacion").toLocalDate(),
                                resultSet.getString("motivo_solicitado"),
                                resultSet.getDate("fecha_afiliacion").toLocalDate(),
                                resultSet.getBigDecimal("saldo_disponible"),
                                resultSet.getBigDecimal("valor_embargos"),
                                resultSet.getLong("valor_matricula"),
                                resultSet.getLong("monto_solicitado")
                        ),
                        new ResultadoSimulacion(
                                CodigoResultado.valueOf(resultSet.getString("codigo_resultado")),
                                resultSet.getLong("monto_aprobado"),
                                Optional.ofNullable(resultSet.getDate("fecha_valoracion")).map(Date::toLocalDate)
                        )
                ),
                id
        );
        return filas.stream().findFirst();
    }
}
