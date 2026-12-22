package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
class SimulacionCommandController {

    private static final Logger LOG = LoggerFactory.getLogger(SimulacionCommandController.class);

    private final SimularRetiroHandler handler;

    SimulacionCommandController(SimularRetiroHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SimulacionResponse simular(@RequestBody SimulacionRequest peticion) {
        var simulacion = handler.ejecutar(new SimularRetiroCommand(peticion.aSolicitud()));
        LOG.info("Simulación registrada id={} codigo={}", simulacion.id(), simulacion.resultado().codigoResultado());
        return SimulacionResponse.de(simulacion.id(), simulacion.resultado());
    }
}
