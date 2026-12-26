package co.com.proteccion.cis.retiros.infrastructure.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Las mismas pruebas con la configuración de producción (application.yml, sin el perfil test).
 * Solo corre con PRUEBA_POSTGRES=true y DB_URL, DB_USER y DB_PASSWORD de una base desechable:
 * aplica las migraciones en ella.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "PRUEBA_POSTGRES", matches = "true",
        disabledReason = "Requiere una base PostgreSQL desechable")
@DisplayName("Persistencia en PostgreSQL")
class PersistenciaPostgresTest extends PersistenciaSimulacionesContrato {
}
