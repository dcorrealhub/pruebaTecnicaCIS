package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.LecturaSimulaciones;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/** Consulta: devuelve una simulación guardada, sin recalcularla. */
@Service
public class ConsultarSimulacionHandler {

    private final LecturaSimulaciones lectura;

    public ConsultarSimulacionHandler(LecturaSimulaciones lectura) {
        this.lectura = lectura;
    }

    @Transactional(readOnly = true)
    public Optional<Simulacion> ejecutar(UUID id) {
        return lectura.buscarPorId(id);
    }
}
