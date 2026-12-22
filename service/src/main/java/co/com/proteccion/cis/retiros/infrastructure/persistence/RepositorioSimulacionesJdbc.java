package co.com.proteccion.cis.retiros.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionRegistrada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;

/** Adaptador JDBC. Todas las consultas usan parámetros enlazados. */
public final class RepositorioSimulacionesJdbc implements RegistroSimulaciones, ConsultaSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible,
                valor_embargos, valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado,
                fecha_valoracion)
            VALUES (:id, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible,
                :valorEmbargos, :valorMatricula, :montoSolicitado, :codigo, :montoAprobado, :fechaValoracion)
            """;

    private static final String BUSCAR = """
            SELECT id, fecha_radicacion, motivo, codigo_resultado, monto_aprobado, fecha_valoracion
            FROM simulacion
            WHERE id = :id
            """;

    private final JdbcClient jdbc;

    public RepositorioSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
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
                .param("codigo", resultado.codigo().name())
                .param("montoAprobado", resultado.montoAprobado())
                .param("fechaValoracion", resultado.fechaValoracion().orElse(null), java.sql.Types.DATE)
                .update();
    }

    @Override
    public Optional<SimulacionRegistrada> buscarPorId(UUID id) {
        return jdbc.sql(BUSCAR).param("id", id).query((fila, numero) -> mapear(fila)).optional();
    }

    private static SimulacionRegistrada mapear(ResultSet fila) throws SQLException {
        var resultado = new ResultadoSimulacion(
                CodigoResultado.valueOf(fila.getString("codigo_resultado")),
                fila.getBigDecimal("monto_aprobado"),
                Optional.ofNullable(fila.getObject("fecha_valoracion", LocalDate.class)));
        return new SimulacionRegistrada(
                fila.getObject("id", UUID.class),
                fila.getObject("fecha_radicacion", LocalDate.class),
                fila.getString("motivo"),
                resultado);
    }
}
