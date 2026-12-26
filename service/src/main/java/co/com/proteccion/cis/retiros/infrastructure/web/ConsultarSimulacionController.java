package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Sección 5.2: devuelve una simulación guardada. */
@RestController
class ConsultarSimulacionController {

    /** UUID.fromString acepta formas abreviadas como 1-1-1-1-1. */
    private static final String UUID_COMPLETO = "[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}";

    private final ConsultarSimulacionHandler handler;

    ConsultarSimulacionController(ConsultarSimulacionHandler handler) {
        this.handler = handler;
    }

    @GetMapping(path = SimularRetiroController.RUTA + "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    SimulacionResponse consultar(@PathVariable("id") @Pattern(regexp = UUID_COMPLETO) String id) {
        return SimulacionResponse.de(handler.manejar(new ConsultarSimulacionQuery(UUID.fromString(id))));
    }
}
