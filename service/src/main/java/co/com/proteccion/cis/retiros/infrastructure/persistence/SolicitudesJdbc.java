package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Resultado;
import co.com.proteccion.cis.retiros.domain.model.Solicitud;
import co.com.proteccion.cis.retiros.domain.port.Solicitudes;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public class SolicitudesJdbc implements Solicitudes {
    private final JdbcClient jdbc;

    public SolicitudesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Solicitud> buscarParaActualizar(String id) {
        return jdbc.sql("""
                SELECT fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible,
                       valor_embargos, valor_matricula, monto_solicitado
                FROM solicitudes WHERE id_solicitud = ? FOR UPDATE
                """).param(id).query(Solicitud.class).optional();
    }

    @Override
    public void actualizar(String id, Resultado resultado) {
        int filas = jdbc.sql("""
                UPDATE solicitudes SET codigo = ?, monto_aprobado = ?, fecha_valoracion = ?
                WHERE id_solicitud = ?
                """).params(resultado.codigo().name(), resultado.montoAprobado(),
                resultado.fechaValoracion(), id).update();
        if (filas != 1) {
            throw new IllegalStateException("Se esperaba actualizar una solicitud");
        }
    }

    @Override
    public Optional<Resultado> consultar(String id) {
        return jdbc.sql("""
                SELECT codigo, monto_aprobado, fecha_valoracion FROM solicitudes WHERE id_solicitud = ?
                """).param(id).query(rs -> {
            if (!rs.next()) {
                return Optional.of(Resultado.inexistente());
            }
            String codigo = rs.getString("codigo");
            if (codigo == null) {
                return Optional.<Resultado>empty();
            }
            return Optional.of(new Resultado(CodigoResultado.valueOf(codigo),
                    rs.getBigDecimal("monto_aprobado"), rs.getObject("fecha_valoracion", LocalDate.class)));
        });
    }
}
