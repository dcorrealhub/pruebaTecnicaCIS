package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/**
 * Lado de escritura de la API de simulaciones.
 */
@RestController
@RequestMapping(SimulacionCommandController.RUTA)
public class SimulacionCommandController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private final SimularRetiroHandler handler;

    public SimulacionCommandController(SimularRetiroHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    public ResponseEntity<SimulacionCreadaResponse> simular(@Valid @RequestBody SimulacionRequest request) {
        UUID id = handler.manejar(new SimularRetiroCommand(request.aSolicitud()));
        // Ruta relativa: no depende del encabezado Host, que el cliente puede falsificar.
        return ResponseEntity.created(URI.create(RUTA + "/" + id)).body(new SimulacionCreadaResponse(id));
    }
}
