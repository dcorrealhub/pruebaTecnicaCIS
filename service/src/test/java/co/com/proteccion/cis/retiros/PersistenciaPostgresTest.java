package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.application.command.SimularRetiro;
import co.com.proteccion.cis.retiros.domain.model.Resultado;
import co.com.proteccion.cis.retiros.infrastructure.persistence.SolicitudesJdbc;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
@ActiveProfiles("paridad")
class PersistenciaPostgresTest {
    @Autowired SimularRetiro comando;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource fuente;
    @SpyBean SolicitudesJdbc solicitudes;

    @Test
    void confirmaElResultadoVisibleDesdeOtraConexion() throws Exception {
        jdbc.update("""
                INSERT INTO solicitudes (id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                    saldo_disponible, valor_embargos, valor_matricula, monto_solicitado)
                VALUES ('TX2','2026-05-10','VI','2025-05-31',100,0,0,90)
                """);
        try (var conexion = fuente.getConnection()) {
            comando.ejecutar("TX2");
            try (var sentencia = conexion.prepareStatement(
                    "SELECT codigo, monto_aprobado, fecha_valoracion FROM solicitudes WHERE id_solicitud='TX2'");
                 var fila = sentencia.executeQuery()) {
                assertThat(fila.next()).isTrue();
                assertThat(fila.getString(1)).isEqualTo("A00");
                assertThat(fila.getBigDecimal(2)).isEqualByComparingTo("90");
                assertThat(fila.getObject(3, java.time.LocalDate.class)).isEqualTo(java.time.LocalDate.of(2026, 5, 10));
            }
        } finally {
            jdbc.update("DELETE FROM solicitudes WHERE id_solicitud='TX2'");
        }
    }

    @Test
    void unaFallaPosteriorALaEscrituraRevierteLaOperacionCompleta() {
        jdbc.update("""
                INSERT INTO solicitudes (id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                    saldo_disponible, valor_embargos, valor_matricula, monto_solicitado)
                VALUES ('TX1','2026-05-10','VI','2025-05-31',100,0,0,90)
                """);
        try {
            String consulta = "SELECT codigo FROM solicitudes WHERE id_solicitud='TX1'";
            doAnswer(invocacion -> {
                invocacion.callRealMethod();
                assertThat(jdbc.queryForObject(consulta, String.class)).isEqualTo("A00");
                try (var conexion = fuente.getConnection();
                     var sentencia = conexion.prepareStatement(consulta);
                     var fila = sentencia.executeQuery()) {
                    assertThat(fila.next()).isTrue();
                    assertThat(fila.getString(1)).isNull();
                }
                throw new IllegalStateException("Fallo sintético");
            }).when(solicitudes).actualizar(eq("TX1"), any(Resultado.class));

            assertThatThrownBy(() -> comando.ejecutar("TX1"))
                    .isInstanceOf(IllegalStateException.class).hasMessage("Fallo sintético");
            assertThat(jdbc.queryForObject(consulta, String.class)).isNull();
        } finally {
            jdbc.update("DELETE FROM solicitudes WHERE id_solicitud='TX1'");
        }
    }
}
