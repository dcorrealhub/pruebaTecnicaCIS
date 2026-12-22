package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Lado de escritura: crea simulaciones. */
@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
class SimulacionComandoController {

    private static final Logger LOG = LoggerFactory.getLogger(SimulacionComandoController.class);

    private final SimularRetiroHandler handler;

    SimulacionComandoController(SimularRetiroHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    ResponseEntity<SimulacionCreadaResponse> simular(@Valid @RequestBody SimularRetiroRequest peticion) {
        Simulacion simulacion = handler.ejecutar(new SimularRetiroCommand(peticion.aDominio()));
        LOG.info("Simulación {} creada con código {}", simulacion.id(), simulacion.resultado().codigo());
        var ubicacion = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").build(simulacion.id());
        return ResponseEntity.created(ubicacion).cacheControl(CacheControl.noStore())
                .body(SimulacionCreadaResponse.desde(simulacion));
    }
}
