package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.LecturaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
class SimulacionJdbcRepository implements RegistroSimulaciones, LecturaSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion_retiro
              (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
               valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String BUSCAR = """
            SELECT id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                   valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion
              FROM simulacion_retiro
             WHERE id = ?
            """;

    private final JdbcClient jdbc;

    SimulacionJdbcRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Simulacion simulacion) {
        SolicitudRetiro solicitud = simulacion.solicitud();
        ResultadoSimulacion resultado = simulacion.resultado();
        jdbc.sql(INSERTAR)
                .params(simulacion.id(), solicitud.fechaRadicacion(), solicitud.motivo(), solicitud.fechaAfiliacion(),
                        solicitud.saldoDisponible(), solicitud.valorEmbargos(), solicitud.valorMatricula(),
                        solicitud.montoSolicitado(), resultado.codigo().name(), resultado.montoAprobado(),
                        resultado.fechaValoracion())
                .update();
    }

    @Override
    public Optional<Simulacion> buscarPorId(UUID id) {
        return jdbc.sql(BUSCAR).param(id).query(SimulacionJdbcRepository::leer).optional();
    }

    private static Simulacion leer(ResultSet fila, int numero) throws SQLException {
        SolicitudRetiro solicitud = new SolicitudRetiro(
                fila.getObject("fecha_radicacion", LocalDate.class),
                fila.getString("motivo"),
                fila.getObject("fecha_afiliacion", LocalDate.class),
                fila.getBigDecimal("saldo_disponible"),
                fila.getBigDecimal("valor_embargos"),
                fila.getBigDecimal("valor_matricula"),
                fila.getBigDecimal("monto_solicitado"));
        ResultadoSimulacion resultado = new ResultadoSimulacion(
                CodigoResultado.valueOf(fila.getString("codigo_resultado")),
                fila.getBigDecimal("monto_aprobado"),
                fila.getObject("fecha_valoracion", LocalDate.class));
        return new Simulacion(fila.getObject("id", UUID.class), solicitud, resultado);
    }
}
