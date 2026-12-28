package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
public class SimulacionesQueryController {
    private final ConsultarSimulacionHandler manejador;

    public SimulacionesQueryController(ConsultarSimulacionHandler manejador) {
        this.manejador = manejador;
    }

    @GetMapping("/{id}")
    public SimulacionResponse consultar(@PathVariable UUID id) {
        return SimulacionResponse.desde(manejador.ejecutar(new ConsultarSimulacionQuery(id)));
    }
}
