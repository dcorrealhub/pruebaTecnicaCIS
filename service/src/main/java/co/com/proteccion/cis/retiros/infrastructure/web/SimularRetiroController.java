package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import jakarta.validation.Valid;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Sección 5.1: crea una simulación. Un rechazo de negocio también es 201. */
@RestController
class SimularRetiroController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private static final Logger LOG = LoggerFactory.getLogger(SimularRetiroController.class);

    private final SimularRetiroHandler handler;

    SimularRetiroController(SimularRetiroHandler handler) {
        this.handler = handler;
    }

    // "produces" hace que un Accept no admitido sea 406 antes de simular y guardar
    @PostMapping(path = RUTA, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<SimulacionResponse> simular(@Valid @RequestBody SimulacionRequest request) {
        Simulacion simulacion = handler.manejar(new SimularRetiroCommand(request.aSolicitud()));
        LOG.info("Simulación {} con resultado {}", simulacion.id(), simulacion.resultado().codigo());
        return ResponseEntity.created(URI.create(RUTA + "/" + simulacion.id())).body(SimulacionResponse.de(simulacion));
    }
}
