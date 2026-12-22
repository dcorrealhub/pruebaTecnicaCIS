package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import java.sql.Types;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Guarda simulaciones en la base de datos. */
@Repository
public class RepositorioSimulacionesJdbc implements RepositorioSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion_retiro (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible,
                valor_embargos, valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado,
                fecha_valoracion, fecha_creacion)
            VALUES (:id, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible,
                :valorEmbargos, :valorMatricula, :montoSolicitado, :codigoResultado, :montoAprobado,
                :fechaValoracion, :fechaCreacion)
            """;

    private final JdbcClient jdbc;

    public RepositorioSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Simulacion simulacion) {
        SolicitudRetiro solicitud = simulacion.solicitud();
        jdbc.sql(INSERTAR)
                .param("id", simulacion.id())
                .param("fechaRadicacion", solicitud.fechaRadicacion())
                .param("motivo", solicitud.motivo())
                .param("fechaAfiliacion", solicitud.fechaAfiliacion())
                .param("saldoDisponible", solicitud.saldoDisponible())
                .param("valorEmbargos", solicitud.valorEmbargos())
                .param("valorMatricula", solicitud.valorMatricula())
                .param("montoSolicitado", solicitud.montoSolicitado())
                .param("codigoResultado", simulacion.resultado().codigo().name())
                .param("montoAprobado", simulacion.resultado().montoAprobado())
                .param("fechaValoracion", simulacion.resultado().fechaValoracion(), Types.DATE)
                .param("fechaCreacion", simulacion.fechaCreacion().atOffset(ZoneOffset.UTC))
                .update();
    }
}
