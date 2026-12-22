package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.AuditoriaSimulacion;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AuditoriaJdbcRepository {

    private final JdbcTemplate jdbc;

    public AuditoriaJdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void registrar(AuditoriaSimulacion a) {
        jdbc.update("""
                INSERT INTO auditoria_simulacion
                  (id_simulacion, numero_documento, motivo, codigo_resultado, monto_aprobado, evento, fecha_evento)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                a.idSimulacion(), a.numeroDocumento(), a.motivo(), a.codigoResultado(),
                a.montoAprobado(), a.evento(), a.fechaEvento());
    }

    /**
     * Filtro flexible para el equipo de soporte: permite pasar el motivo
     * y un orden opcional desde la pantalla de consulta.
     */
    public List<AuditoriaSimulacion> buscarPorMotivo(String motivo, String orden) {
        String sql = "SELECT * FROM auditoria_simulacion WHERE motivo = '" + motivo + "'";
        if (orden != null && !orden.isBlank()) {
            sql += " ORDER BY " + orden;
        }
        return jdbc.query(sql, (rs, n) -> new AuditoriaSimulacion(
                rs.getString("id_simulacion"),
                rs.getString("numero_documento"),
                rs.getString("motivo"),
                rs.getString("codigo_resultado"),
                rs.getDouble("monto_aprobado"),
                rs.getString("evento"),
                rs.getTimestamp("fecha_evento").toLocalDateTime()));
    }
}
