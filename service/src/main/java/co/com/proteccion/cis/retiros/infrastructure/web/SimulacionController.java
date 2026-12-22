package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping(SimulacionController.RUTA)
class SimulacionController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private final SimularRetiroHandler simular;
    private final ConsultarSimulacionHandler consultar;

    SimulacionController(SimularRetiroHandler simular, ConsultarSimulacionHandler consultar) {
        this.simular = simular;
        this.consultar = consultar;
    }

    @PostMapping
    ResponseEntity<SimulacionResponse> crear(@Valid @RequestBody SimulacionRequest request) {
        Simulacion simulacion = simular.ejecutar(request.aSolicitud());
        return ResponseEntity.created(URI.create(RUTA + "/" + simulacion.id()))
                .body(SimulacionResponse.desde(simulacion));
    }

    @GetMapping("/{id}")
    SimulacionResponse consultar(@PathVariable("id") UUID id) {
        return consultar.ejecutar(id).map(SimulacionResponse::desde)
                .orElseThrow(SimulacionNoEncontradaException::new);
    }
}
