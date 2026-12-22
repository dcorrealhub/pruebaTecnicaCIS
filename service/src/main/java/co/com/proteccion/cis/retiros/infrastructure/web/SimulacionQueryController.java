package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Lado de lectura de la API de simulaciones.
 */
@RestController
@RequestMapping(SimulacionCommandController.RUTA)
public class SimulacionQueryController {

    private final ConsultarSimulacionHandler handler;

    public SimulacionQueryController(ConsultarSimulacionHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/{id}")
    public SimulacionResponse consultar(@PathVariable UUID id) {
        return SimulacionResponse.desde(handler.manejar(new ConsultarSimulacionQuery(id)));
    }
}
