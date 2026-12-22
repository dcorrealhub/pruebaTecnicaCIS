package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Guarda y lee simulaciones en PostgreSQL.
 */
@Repository
public class SimulacionJdbcRepository implements RegistroSimulaciones, ConsultaSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion_retiro
              (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
               valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion)
            VALUES
              (:id, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible, :valorEmbargos,
               :valorMatricula, :montoSolicitado, :codigoResultado, :montoAprobado, :fechaValoracion)
            """;

    private static final String BUSCAR_POR_ID = """
            SELECT id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                   valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion
              FROM simulacion_retiro
             WHERE id = :id
            """;

    private final JdbcClient jdbc;

    public SimulacionJdbcRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Simulacion simulacion) {
        SolicitudRetiro solicitud = simulacion.solicitud();
        ResultadoSimulacion resultado = simulacion.resultado();
        jdbc.sql(INSERTAR)
                .param("id", simulacion.id())
                .param("fechaRadicacion", solicitud.fechaRadicacion())
                .param("motivo", solicitud.motivo())
                .param("fechaAfiliacion", solicitud.fechaAfiliacion())
                .param("saldoDisponible", solicitud.saldoDisponible())
                .param("valorEmbargos", solicitud.valorEmbargos())
                .param("valorMatricula", solicitud.valorMatricula())
                .param("montoSolicitado", solicitud.montoSolicitado())
                .param("codigoResultado", resultado.codigo().name())
                .param("montoAprobado", resultado.montoAprobado())
                .param("fechaValoracion", resultado.fechaValoracion().orElse(null), Types.DATE)
                .update();
    }

    @Override
    public Optional<Simulacion> buscarPorId(UUID id) {
        return jdbc.sql(BUSCAR_POR_ID).param("id", id)
                .query((fila, numero) -> mapear(fila)).optional();
    }

    private static Simulacion mapear(ResultSet fila) throws SQLException {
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
                Optional.ofNullable(fila.getObject("fecha_valoracion", LocalDate.class)));
        return new Simulacion(fila.getObject("id", UUID.class), solicitud, resultado);
    }
}
