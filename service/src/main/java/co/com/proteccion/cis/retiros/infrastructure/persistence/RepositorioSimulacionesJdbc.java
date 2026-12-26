package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Types;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Lado de escritura. La base de datos asigna creada_en (C-13). */
public class RepositorioSimulacionesJdbc implements RepositorioSimulaciones {

    private static final String INSERTAR = """
            INSERT INTO simulacion_retiro (
                id, fecha_radicacion, motivo, fecha_afiliacion, saldo_disponible, valor_embargos,
                valor_matricula, monto_solicitado, codigo_resultado, monto_aprobado, fecha_valoracion)
            VALUES (
                :id, :fechaRadicacion, :motivo, :fechaAfiliacion, :saldoDisponible, :valorEmbargos,
                :valorMatricula, :montoSolicitado, :codigoResultado, :montoAprobado, :fechaValoracion)
            """;

    private final JdbcClient jdbc;

    public RepositorioSimulacionesJdbc(JdbcClient jdbc) {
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
                .param("saldoDisponible", exacto(solicitud.saldoDisponible(), 2))
                .param("valorEmbargos", exacto(solicitud.valorEmbargos(), 2))
                .param("valorMatricula", exacto(solicitud.valorMatricula(), 0))
                .param("montoSolicitado", exacto(solicitud.montoSolicitado(), 0))
                .param("codigoResultado", resultado.codigo().name())
                .param("montoAprobado", exacto(resultado.montoAprobado(), 0))
                .param("fechaValoracion", resultado.fechaValoracion(), Types.DATE)
                .update();
    }

    /** La base de datos redondearía sin avisar los decimales de más; aquí se lanza un error. */
    private static BigDecimal exacto(BigDecimal importe, int decimales) {
        return importe.setScale(decimales, RoundingMode.UNNECESSARY);
    }
}
