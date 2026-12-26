package co.com.proteccion.cis.retiros.infrastructure.persistence;

import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Persistencia en H2")
class PersistenciaH2Test extends PersistenciaSimulacionesContrato {
}
