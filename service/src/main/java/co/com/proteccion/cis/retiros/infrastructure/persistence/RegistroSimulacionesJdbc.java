package co.com.proteccion.cis.retiros.infrastructure.persistence;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;

@Repository
class RegistroSimulacionesJdbc implements RegistroSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion_retiro (
                id, creada_por, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion)
            VALUES (
                :id, :creadaPor, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible, :valorEmbargos,
                :valorMatricula, :montoSolicitado, :codigoResultado, :montoAprobado, :fechaValoracion)
            """;

    private final JdbcClient jdbc;

    RegistroSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Simulacion simulacion) {
        var solicitud = simulacion.solicitud();
        var resultado = simulacion.resultado();
        jdbc.sql(INSERTAR)
                .param("id", simulacion.id())
                .param("creadaPor", simulacion.creadaPor())
                .param("fechaRadicacion", solicitud.fechaRadicacion())
                .param("motivo", solicitud.motivo())
                .param("fechaAfiliacion", solicitud.fechaAfiliacion())
                .param("saldoDisponible", solicitud.saldoDisponible())
                .param("valorEmbargos", solicitud.valorEmbargos())
                .param("valorMatricula", solicitud.valorMatricula())
                .param("montoSolicitado", solicitud.montoSolicitado())
                .param("codigoResultado", resultado.codigo().name())
                .param("montoAprobado", resultado.montoAprobado())
                .param("fechaValoracion", resultado.fechaValoracion(), java.sql.Types.DATE)
                .update();
    }
}
