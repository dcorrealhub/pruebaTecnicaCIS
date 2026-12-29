package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lado de consultas: devuelve una simulación guardada, sin recalcularla. */
@RestController
@RequestMapping(RegistroSimulacionController.RUTA)
public class ConsultaSimulacionController {

    private final ConsultarSimulacionHandler consultar;

    public ConsultaSimulacionController(ConsultarSimulacionHandler consultar) {
        this.consultar = consultar;
    }

    @GetMapping("/{id}")
    SimulacionResponse consultar(@PathVariable("id") UUID id) {
        return SimulacionResponse.de(consultar.ejecutar(new ConsultarSimulacionQuery(id)));
    }
}
