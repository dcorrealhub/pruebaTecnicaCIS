package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.sql.Types;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Lado de escritura: guarda la simulación y su explicación en una sola transacción. */
@Repository
public class RegistroSimulacionesJdbc implements RegistroSimulaciones {

    private final JdbcClient jdbc;

    public RegistroSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void guardar(Simulacion simulacion) {
        var solicitud = simulacion.solicitud();
        var resultado = simulacion.resultado();
        jdbc.sql("""
                INSERT INTO simulacion_retiro (id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible,
                    valor_embargos, valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado,
                    fecha_valoracion, creada_en)
                VALUES (:id, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible,
                    :valorEmbargos, :valorMatricula, :montoSolicitado, :codigoResultado, :montoAprobado,
                    :fechaValoracion, :creadaEn)
                """)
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
                .param("fechaValoracion", resultado.fechaValoracion(), Types.DATE)
                .param("creadaEn", simulacion.creadaEn().atOffset(ZoneOffset.UTC))
                .update();

        List<ReglaAplicada> reglas = resultado.reglasAplicadas();
        for (int orden = 0; orden < reglas.size(); orden++) {
            ReglaAplicada regla = reglas.get(orden);
            jdbc.sql("""
                    INSERT INTO simulacion_regla (simulacion_id, orden, regla, resultado, politica, detalle)
                    VALUES (:id, :orden, :regla, :resultado, :politica, :detalle)
                    """)
                    .param("id", simulacion.id())
                    .param("orden", orden + 1)
                    .param("regla", regla.regla())
                    .param("resultado", regla.resultado().name())
                    .param("politica", regla.politica(), Types.VARCHAR)
                    .param("detalle", regla.detalle())
                    .update();
        }
    }
}
