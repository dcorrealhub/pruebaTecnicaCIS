package co.com.proteccion.cis.retiros.infrastructure.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

/** Las mismas pruebas con la configuración de producción. Se activa igual que PersistenciaPostgresTest. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "PRUEBA_POSTGRES", matches = "true",
        disabledReason = "Requiere una base PostgreSQL desechable")
@DisplayName("API en PostgreSQL")
class ApiPostgresTest extends ApiSimulacionesContrato {
}
