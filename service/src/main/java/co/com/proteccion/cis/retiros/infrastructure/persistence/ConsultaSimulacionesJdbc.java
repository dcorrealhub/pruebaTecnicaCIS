package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
class ConsultaSimulacionesJdbc implements ConsultaSimulaciones {

    private static final String BUSCAR = """
            SELECT codigo_resultado, monto_aprobado, fecha_valoracion
            FROM simulacion_retiro
            WHERE id = :id
            """;

    private final JdbcClient jdbc;

    ConsultaSimulacionesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ResultadoSimulacion> buscarResultado(UUID id) {
        return jdbc.sql(BUSCAR)
                .param("id", id)
                .query((fila, numero) -> new ResultadoSimulacion(
                        CodigoResultado.valueOf(fila.getString("codigo_resultado")),
                        fila.getBigDecimal("monto_aprobado"),
                        fila.getObject("fecha_valoracion", LocalDate.class)))
                .optional();
    }
}
