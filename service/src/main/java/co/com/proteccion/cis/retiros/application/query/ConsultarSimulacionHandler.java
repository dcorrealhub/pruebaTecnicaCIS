package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Handler de consulta: solo lectura, nunca escribe (CQRS). */
@Service
public class ConsultarSimulacionHandler {

    private final SimulacionRepository repositorio;

    public ConsultarSimulacionHandler(SimulacionRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public Simulacion manejar(ConsultarSimulacionQuery consulta) {
        return repositorio.buscarPorId(consulta.id())
                .orElseThrow(() -> new SimulacionNoEncontradaException(consulta.id()));
    }
}
