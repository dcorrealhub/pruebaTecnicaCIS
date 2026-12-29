package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRegla;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Lado de lectura: reconstruye la simulación guardada. Nunca escribe ni recalcula. */
@Repository
public class ConsultaSimulacionesJdbc implements ConsultaSimulaciones {

    private final JdbcClient jdbc;

    public ConsultaSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Simulacion> buscarPorId(UUID id) {
        List<ReglaAplicada> reglas = jdbc.sql("""
                SELECT regla, resultado, politica, detalle
                FROM simulacion_regla
                WHERE simulacion_id = :id
                ORDER BY orden
                """)
                .param("id", id)
                .query((fila, n) -> new ReglaAplicada(fila.getString("regla"),
                        ResultadoRegla.valueOf(fila.getString("resultado")), fila.getString("politica"),
                        fila.getString("detalle")))
                .list();
        return jdbc.sql("""
                SELECT id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                    valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion, creada_en
                FROM simulacion_retiro
                WHERE id = :id
                """)
                .param("id", id)
                .query((fila, n) -> simulacion(fila, reglas))
                .optional();
    }

    private static Simulacion simulacion(ResultSet fila, List<ReglaAplicada> reglas) throws SQLException {
        var solicitud = new SolicitudRetiro(
                fila.getObject("fecha_radicacion", LocalDate.class),
                fila.getString("motivo"),
                fila.getObject("fecha_afiliacion", LocalDate.class),
                fila.getBigDecimal("saldo_disponible"),
                fila.getBigDecimal("valor_embargos"),
                fila.getBigDecimal("valor_matricula"),
                fila.getBigDecimal("monto_solicitado"));
        var resultado = new ResultadoSimulacion(
                CodigoResultado.valueOf(fila.getString("codigo_resultado")),
                fila.getBigDecimal("monto_aprobado"),
                fila.getObject("fecha_valoracion", LocalDate.class),
                reglas);
        return new Simulacion(fila.getObject("id", UUID.class), solicitud, resultado,
                fila.getObject("creada_en", OffsetDateTime.class).toInstant());
    }
}
