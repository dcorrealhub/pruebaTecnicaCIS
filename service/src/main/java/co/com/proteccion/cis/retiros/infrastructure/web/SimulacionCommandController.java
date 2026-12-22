package co.com.proteccion.cis.retiros.infrastructure.web;

import java.net.URI;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import jakarta.validation.Valid;

/** Lado de escritura. */
@RestController
@RequestMapping(RutasApi.SIMULACIONES)
public class SimulacionCommandController {

    private static final Logger LOG = LoggerFactory.getLogger(SimulacionCommandController.class);

    private final SimularRetiroHandler handler;

    public SimulacionCommandController(SimularRetiroHandler handler) {
        this.handler = Objects.requireNonNull(handler, "handler");
    }

    /** Responde 201 tanto en aprobación como en rechazo de negocio: en ambos casos se crea la simulación. */
    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SimulacionCreadaResponse> simular(@Valid @RequestBody SimulacionRequest peticion) {
        Simulacion simulacion = handler.ejecutar(peticion.aSolicitud());
        LOG.info("Simulación {} creada con código {}", simulacion.id(), simulacion.resultado().codigo());
        return ResponseEntity.created(URI.create(RutasApi.SIMULACIONES + "/" + simulacion.id()))
                .body(SimulacionCreadaResponse.de(simulacion));
    }
}
