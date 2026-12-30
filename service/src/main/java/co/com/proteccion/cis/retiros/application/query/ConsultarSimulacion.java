package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.Resultado;
import co.com.proteccion.cis.retiros.domain.port.Solicitudes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ConsultarSimulacion {
    private final Solicitudes solicitudes;

    public ConsultarSimulacion(Solicitudes solicitudes) {
        this.solicitudes = solicitudes;
    }

    @Transactional(readOnly = true)
    public Optional<Resultado> ejecutar(String id) {
        return solicitudes.consultar(id);
    }
}
