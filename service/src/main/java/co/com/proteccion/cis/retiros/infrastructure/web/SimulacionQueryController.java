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
class SimulacionQueryController {

    private final ConsultarSimulacionHandler handler;

    SimulacionQueryController(ConsultarSimulacionHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/{id}")
    SimulacionResponse consultar(@PathVariable("id") String id) {
        UUID uuid = aUuid(id);
        return handler.ejecutar(new ConsultarSimulacionQuery(uuid))
                .map(resultado -> SimulacionResponse.de(uuid, resultado))
                .orElseThrow(SimulacionNoEncontradaException::new);
    }

    /** {@link UUID#fromString} admite textos incompletos como {@code 1-1-1-1-1}; aquí se exige el formato completo. */
    private static UUID aUuid(String id) {
        try {
            UUID uuid = UUID.fromString(id);
            if (uuid.toString().equalsIgnoreCase(id)) {
                return uuid;
            }
        } catch (IllegalArgumentException e) {
            throw new IdInvalidoException();
        }
        throw new IdInvalidoException();
    }
}
